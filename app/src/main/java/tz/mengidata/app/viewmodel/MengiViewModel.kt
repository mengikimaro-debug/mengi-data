package tz.mengidata.app.viewmodel

import android.app.Application
import android.content.ClipData
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import tz.mengidata.app.MengiApplication
import tz.mengidata.app.backup.AndroidSystemBackupScheduler
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.EmptyCoroutineContext
import tz.mengidata.app.system.BankMobileMoneyNotificationService
import tz.mengidata.app.system.DeviceHardwareSnapshot
import tz.mengidata.app.system.DevicePerformanceEngine
import tz.mengidata.app.system.DevicePerformanceProfile
import tz.mengidata.app.system.OptimizationReport
import tz.mengidata.app.system.PerformanceModePreference
import tz.mengidata.app.system.SystemHealthSnapshot
import tz.mengidata.app.system.SystemStabilityEngine
import tz.mengidata.app.data.accounting.AccountAlertParser
import tz.mengidata.app.data.accounting.AccountBalanceVault
import tz.mengidata.app.data.accounting.AutoAccountingEngine
import tz.mengidata.app.data.accounting.AutoBucket
import tz.mengidata.app.data.accounting.BillsComparisonEngine
import tz.mengidata.app.data.accounting.BillsComparisonSummary
import tz.mengidata.app.data.accounting.BusinessHealthEngine
import tz.mengidata.app.data.accounting.BusinessHealthReport
import tz.mengidata.app.data.accounting.CategoryAnalyticsEngine
import tz.mengidata.app.data.accounting.CategoryAnalyticsReport
import tz.mengidata.app.data.accounting.DetectedAccountBalance
import tz.mengidata.app.data.accounting.DetectedAccountKind
import tz.mengidata.app.data.accounting.DetectedAccountsSummary
import tz.mengidata.app.data.accounting.FinancialMathEngine
import tz.mengidata.app.data.accounting.NetworkFeeEngine
import tz.mengidata.app.data.accounting.NetworkFeeSummary
import tz.mengidata.app.data.accounting.PartyDirectoryEngine
import tz.mengidata.app.data.accounting.PartySummary
import tz.mengidata.app.data.accounting.SpendingAlertEngine
import tz.mengidata.app.data.accounting.SpendingAlertState
import tz.mengidata.app.data.accounting.UniqueIdentityGuard
import tz.mengidata.app.data.accounting.WalletEngine
import tz.mengidata.app.data.accounting.WalletSnapshot
import tz.mengidata.app.data.accounting.ZeroLossLedgerSummary
import java.math.BigDecimal
import tz.mengidata.app.data.db.BillEntity
import tz.mengidata.app.data.db.BusinessSettingsEntity
import tz.mengidata.app.data.db.DeletedRecordEntity
import tz.mengidata.app.data.db.InvoiceEntity
import tz.mengidata.app.data.db.InvoiceItemEntity
import tz.mengidata.app.data.db.InvoiceWithItems
import tz.mengidata.app.data.db.MengiDatabase
import tz.mengidata.app.data.db.PendingTransactionEntity
import tz.mengidata.app.data.db.PhoneStorageStatus
import tz.mengidata.app.data.db.SavedPublicPdf
import tz.mengidata.app.data.db.SavingsGoalEntity
import tz.mengidata.app.data.db.SavingsLogEntity
import tz.mengidata.app.data.db.TransactionCategoryEntity
import tz.mengidata.app.data.db.TransactionEntity
import tz.mengidata.app.data.pdf.FinancialStatementPdfGenerator
import tz.mengidata.app.data.pdf.InvoicePdfGenerator
import tz.mengidata.app.data.pdf.PdfPageFormat
import java.io.File
import tz.mengidata.app.data.currency.CurrencyExchangeService
import tz.mengidata.app.data.prefs.AppPreferences
import tz.mengidata.app.data.repository.FinanceRepository
import tz.mengidata.app.i18n.AppLanguage
import tz.mengidata.app.i18n.FormatUtils
import tz.mengidata.app.i18n.PeriodFilter
import tz.mengidata.app.i18n.ThemeMode
import tz.mengidata.app.i18n.tr
import tz.mengidata.app.ui.components.ExcelReportPreviewState
import tz.mengidata.app.ui.components.MonthlyChartPoint
import tz.mengidata.app.ui.components.MonthlyTrendPoint
import tz.mengidata.app.ui.components.PdfDocumentKind
import tz.mengidata.app.ui.components.StatementPdfPreviewState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeout
import tz.mengidata.app.notifications.EveningReminderScheduler
import tz.mengidata.app.notifications.LargeBillWarningPopup
import tz.mengidata.app.notifications.MengiNotificationManager
import tz.mengidata.app.notifications.PhonePermissionsSnapshot
import tz.mengidata.app.security.AppBiometricAuthenticator
import tz.mengidata.app.security.AppBiometricStatus
import tz.mengidata.app.security.BiometricAvailability
import tz.mengidata.app.security.CopyrightIntegrityReport
import tz.mengidata.app.security.CopyrightVault
import tz.mengidata.app.security.UninstallGuardSession
import tz.mengidata.app.security.UninstallGuardStatus
import tz.mengidata.app.security.UninstallProtectionManager
import tz.mengidata.app.updater.AppUpdateManager
import tz.mengidata.app.updater.InstallResultEvent
import tz.mengidata.app.updater.UpdateInfo
import tz.mengidata.app.updater.UpdateInstallEventBus
import tz.mengidata.app.updater.UpdateUiState

data class SnackbarNotice(
    val message: String,
    val undoActionLabel: String? = null,
    val onUndo: (() -> Unit)? = null
)

data class PendingFileExport(
    val filename: String,
    val mimeType: String,
    val bytes: ByteArray
)

data class PastMonthSummary(
    val monthKey: String,
    val label: String,
    val income: Double = 0.0,
    val expense: Double = 0.0,
    val householdBills: Double = 0.0,
    val savingsOutflow: Double = 0.0,
    val netBalance: Double = 0.0,
    val operatingIncome: Double = 0.0,
    val savingsWithdrawals: Double = 0.0,
    val realOutflow: Double = 0.0,
    val realNetBalance: Double = 0.0,
    val transactionCount: Int = 0
)

data class DashboardMetrics(
    val periodIncome: Double = 0.0,
    val periodOperatingIncome: Double = 0.0,
    val periodSavingsWithdrawals: Double = 0.0,
    val periodExpense: Double = 0.0,
    val periodDirectExpenses: Double = 0.0,
    val periodBillsPaid: Double = 0.0,
    val periodNetworkFees: Double = 0.0,
    val periodDependsSpent: Double = 0.0,
    val periodHouseholdBills: Double = 0.0,
    val periodSavingsOutflow: Double = 0.0,
    val periodRealOutflow: Double = 0.0,
    val periodTotalOutflow: Double = 0.0,
    val todayHouseholdBills: Double = 0.0,
    val netProfit: Double = 0.0,
    val periodRealNet: Double = 0.0,
    val periodTransfersCount: Int = 0,
    val periodTransfersVolume: Double = 0.0,
    val periodBalanceSyncNet: Double = 0.0,
    val receivablesBalance: Double = 0.0,
    val unpaidBillsTotal: Double = 0.0,
    val overdueBillsCount: Int = 0,
    val pendingReceivables: Double = 0.0,
    val pendingPayables: Double = 0.0,
    val pendingPaidSynced: Double = 0.0,
    val pendingIncomingTotal: Double = 0.0,
    val pendingIncomingReceived: Double = 0.0,
    val pendingIncomingCount: Int = 0,
    val pendingIncomingItems: List<PendingTransactionEntity> = emptyList(),
    val pendingOutgoingPaid: Double = 0.0,
    val pendingOutgoingCount: Int = 0,
    val totalSavings: Double = 0.0,
    val totalSavingsTarget: Double = 0.0,
    val chartPoints: List<MonthlyChartPoint> = emptyList(),
    val spendingTrendPoints: List<MonthlyTrendPoint> = emptyList(),
    val completedPastMonths: List<PastMonthSummary> = emptyList(),
    val activePeriodLabel: String = "",
    val recentTransactions: List<TransactionEntity> = emptyList()
)

class MengiViewModel(application: Application) : AndroidViewModel(application) {
    private val mengiApp = application as? MengiApplication
    private val prefs = mengiApp?.prefs ?: AppPreferences(application)
    private val database = mengiApp?.database ?: MengiDatabase.getInstance(application)
    private val repository = mengiApp?.repository ?: FinanceRepository(application, database, prefs)
    val updateManager = mengiApp?.updateManager ?: AppUpdateManager(application)
    val notificationManager = mengiApp?.notificationManager ?: MengiNotificationManager(application)

    private val mainHandler = Handler(Looper.getMainLooper())

    private val safeExceptionHandler = CoroutineExceptionHandler { _, throwable ->
        if (throwable is CancellationException) return@CoroutineExceptionHandler
        Log.e("MengiViewModel", "Guarded coroutine failure", throwable)
        emitNotice(
            tr(
                language.value,
                "Hitilafu ya muda imezuiwa salama: ${throwable.localizedMessage ?: "jaribu tena"}.",
                "Temporary error safely handled: ${throwable.localizedMessage ?: "please try again"}."
            )
        )
    }

    private fun launchSafe(
        context: CoroutineContext = EmptyCoroutineContext,
        block: suspend CoroutineScope.() -> Unit
    ): Job = viewModelScope.launch(context + safeExceptionHandler, block = block)

    val themeMode: StateFlow<ThemeMode> = prefs.themeMode
    val dynamicColorEnabled: StateFlow<Boolean> = prefs.dynamicColorEnabled
    val highContrastEnabled: StateFlow<Boolean> = prefs.highContrastEnabled
    val performanceMode: StateFlow<PerformanceModePreference> = prefs.performanceMode
    val language: StateFlow<AppLanguage> = prefs.language
    val autoUpdateEnabled: StateFlow<Boolean> = prefs.autoUpdateEnabled
    val lastUpdateCheckMs: StateFlow<Long> = prefs.lastUpdateCheckMs
    val autoPhoneBackupEnabled: StateFlow<Boolean> = prefs.autoPhoneBackupEnabled
    val pendingReinstallRestore: StateFlow<Boolean> = prefs.pendingReinstallRestore
    val restorePromptDismissed: StateFlow<Boolean> = prefs.restorePromptDismissed
    val privacyMaskEnabled: StateFlow<Boolean> = prefs.privacyMaskEnabled
    val antiScreenCopyEnabled: StateFlow<Boolean> = prefs.antiScreenCopyEnabled
    val pinLockEnabled: StateFlow<Boolean> = prefs.pinLockEnabled
    val biometricLockEnabled: StateFlow<Boolean> = prefs.biometricLockEnabled
    val notificationsEnabled: StateFlow<Boolean> = prefs.notificationsEnabled
    val billAlertsEnabled: StateFlow<Boolean> = prefs.billAlertsEnabled
    val transactionAlertsEnabled: StateFlow<Boolean> = prefs.transactionAlertsEnabled
    val savingsAlertsEnabled: StateFlow<Boolean> = prefs.savingsAlertsEnabled
    val systemAlertsEnabled: StateFlow<Boolean> = prefs.systemAlertsEnabled
    val largeBillThreshold: StateFlow<Double> = prefs.largeBillThreshold

    // Non-blocking lightweight defaults on cold launch; hydrated immediately on Dispatchers.IO in init
    private val _deviceTelemetry = MutableStateFlow(DeviceHardwareSnapshot())
    val deviceTelemetry: StateFlow<DeviceHardwareSnapshot> = _deviceTelemetry.asStateFlow()

    private val _isOptimizingPerformance = MutableStateFlow(false)
    val isOptimizingPerformance: StateFlow<Boolean> = _isOptimizingPerformance.asStateFlow()

    private val _lastOptimizationReport = MutableStateFlow<OptimizationReport?>(null)
    val lastOptimizationReport: StateFlow<OptimizationReport?> = _lastOptimizationReport.asStateFlow()

    private val _systemHealth = MutableStateFlow(SystemHealthSnapshot())
    val systemHealth: StateFlow<SystemHealthSnapshot> = _systemHealth.asStateFlow()

    @Volatile
    private var lastAppliedSqlTierKey: String = ""

    @Volatile
    private var activeWindowRefreshHz: Int = _deviceTelemetry.value.refreshRateHz

    @Volatile
    private var lastAndroidPerfSignalMs: Long = 0L

    private val maintenanceMutex = Mutex()

    val devicePerformance: StateFlow<DevicePerformanceProfile> = combine(
        _deviceTelemetry,
        performanceMode
    ) { hw, mode ->
        DevicePerformanceEngine.resolveProfile(hw, mode)
    }
        .catch { emit(DevicePerformanceEngine.resolveProfile(DeviceHardwareSnapshot(), prefs.performanceMode.value)) }
        .distinctUntilChanged { old, new ->
            old.selectedMode == new.selectedMode &&
                old.resolvedTier == new.resolvedTier &&
                old.animationScale == new.animationScale &&
                old.navTransitionMs == new.navTransitionMs &&
                old.targetRefreshRateHz == new.targetRefreshRateHz &&
                old.sqliteCacheKb == new.sqliteCacheKb &&
                old.sqliteMmapBytes == new.sqliteMmapBytes &&
                old.sqliteTempInMemory == new.sqliteTempInMemory &&
                old.isCompactScreen == new.isCompactScreen
        }
        .stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            DevicePerformanceEngine.resolveProfile(_deviceTelemetry.value, prefs.performanceMode.value)
        )

    private val _isAppUnlocked = MutableStateFlow(
        !(prefs.pinLockEnabled.value || prefs.biometricLockEnabled.value)
    )
    val isAppUnlocked: StateFlow<Boolean> = _isAppUnlocked.asStateFlow()

    @Volatile
    private var backgroundedAtMillis: Long = 0L

    @Volatile
    private var autoLockSuppressedUntilMillis: Long = 0L

    private val _appBiometricStatus = MutableStateFlow(
        if (prefs.biometricLockEnabled.value) AppBiometricStatus.READY else AppBiometricStatus.UNAVAILABLE
    )
    val appBiometricStatus: StateFlow<AppBiometricStatus> = _appBiometricStatus.asStateFlow()

    private val _uninstallGuardStatus = MutableStateFlow(UninstallGuardStatus())
    val uninstallGuardStatus: StateFlow<UninstallGuardStatus> = _uninstallGuardStatus.asStateFlow()

    private val _uninstallProtectionActive = MutableStateFlow(false)
    val uninstallProtectionActive: StateFlow<Boolean> = _uninstallProtectionActive.asStateFlow()

    private val _biometricAvailability = MutableStateFlow(BiometricAvailability.READY)
    val biometricAvailability: StateFlow<BiometricAvailability> = _biometricAvailability.asStateFlow()

    private val _copyrightIntegrity = MutableStateFlow(CopyrightIntegrityReport())
    val copyrightIntegrity: StateFlow<CopyrightIntegrityReport> = _copyrightIntegrity.asStateFlow()

    private val _phonePermissions = MutableStateFlow(PhonePermissionsSnapshot())
    val phonePermissions: StateFlow<PhonePermissionsSnapshot> = _phonePermissions.asStateFlow()

    private val _savedPublicPdfs = MutableStateFlow<List<SavedPublicPdf>>(emptyList())
    val savedPublicPdfs: StateFlow<List<SavedPublicPdf>> = _savedPublicPdfs.asStateFlow()

    private val _largeBillWarningPopup = MutableStateFlow<LargeBillWarningPopup?>(null)
    val largeBillWarningPopup: StateFlow<LargeBillWarningPopup?> = _largeBillWarningPopup.asStateFlow()
    private var warningDismissJob: Job? = null

    private val _isConvertingCurrency = MutableStateFlow(false)
    val isConvertingCurrency: StateFlow<Boolean> = _isConvertingCurrency.asStateFlow()

    private val warmSharing = SharingStarted.WhileSubscribed(
        stopTimeoutMillis = 60_000L,
        replayExpirationMillis = Long.MAX_VALUE
    )

    val settings: StateFlow<BusinessSettingsEntity> = repository.settingsFlow
        .catch { emit(BusinessSettingsEntity()) }
        .stateIn(
            viewModelScope,
            warmSharing,
            BusinessSettingsEntity()
        )

    val transactions: StateFlow<List<TransactionEntity>> = repository.transactionsFlow
        .catch { emit(emptyList()) }
        .stateIn(
            viewModelScope,
            warmSharing,
            emptyList()
        )

    val invoices: StateFlow<List<InvoiceWithItems>> = repository.invoicesFlow
        .catch { emit(emptyList()) }
        .stateIn(
            viewModelScope,
            warmSharing,
            emptyList()
        )

    val bills: StateFlow<List<BillEntity>> = repository.billsFlow
        .catch { emit(emptyList()) }
        .stateIn(
            viewModelScope,
            warmSharing,
            emptyList()
        )

    val savingsGoals: StateFlow<List<SavingsGoalEntity>> = repository.savingsGoalsFlow
        .catch { emit(emptyList()) }
        .stateIn(
            viewModelScope,
            warmSharing,
            emptyList()
        )

    val savingsLogs: StateFlow<List<SavingsLogEntity>> = repository.savingsLogsFlow
        .catch { emit(emptyList()) }
        .stateIn(
            viewModelScope,
            warmSharing,
            emptyList()
        )

    val categories: StateFlow<List<TransactionCategoryEntity>> = repository.categoriesFlow
        .catch { emit(CategoryAnalyticsEngine.defaultCategories()) }
        .stateIn(
            viewModelScope,
            warmSharing,
            CategoryAnalyticsEngine.defaultCategories()
        )

    val deletedRecords: StateFlow<List<DeletedRecordEntity>> = repository.deletedRecordsFlow
        .catch { emit(emptyList()) }
        .stateIn(
            viewModelScope,
            warmSharing,
            emptyList()
        )

    val pendingTransactions: StateFlow<List<PendingTransactionEntity>> = repository.pendingTransactionsFlow
        .catch { emit(emptyList()) }
        .stateIn(
            viewModelScope,
            warmSharing,
            emptyList()
        )

    private val _selectedPeriod = MutableStateFlow(PeriodFilter.MONTH)
    val selectedPeriod: StateFlow<PeriodFilter> = _selectedPeriod.asStateFlow()

    private val _selectedPastMonthKey = MutableStateFlow(FormatUtils.previousMonthKey())
    val selectedPastMonthKey: StateFlow<String> = _selectedPastMonthKey.asStateFlow()

    val categoryAnalytics: StateFlow<CategoryAnalyticsReport> = combine(
        transactions,
        categories,
        selectedPeriod,
        selectedPastMonthKey
    ) { txns, cats, period, pastMonthKey ->
        CategoryAnalyticsEngine.analyze(txns, cats, period, pastMonthKey)
    }
        .catch { emit(CategoryAnalyticsReport()) }
        .conflate()
        .flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(viewModelScope, warmSharing, CategoryAnalyticsReport())

    private val _selectedBillMonthKey = MutableStateFlow(FormatUtils.currentMonthKey())
    val selectedBillMonthKey: StateFlow<String> = _selectedBillMonthKey.asStateFlow()

    fun selectBillMonth(monthKey: String) {
        val clean = FormatUtils.monthKey(monthKey)
        if (clean.isNotBlank()) {
            _selectedBillMonthKey.value = clean
            val currentMonth = FormatUtils.currentMonthKey()
            if (clean == currentMonth) {
                if (_selectedPeriod.value == PeriodFilter.LAST_MONTHS) {
                    _selectedPeriod.value = PeriodFilter.MONTH
                }
            } else if (clean < currentMonth) {
                _selectedPastMonthKey.value = clean
                _selectedPeriod.value = PeriodFilter.LAST_MONTHS
            }
        }
    }

    val billsComparison: StateFlow<BillsComparisonSummary> = combine(
        bills,
        transactions,
        selectedBillMonthKey
    ) { bls, txns, billMonth ->
        BillsComparisonEngine.analyze(
            bills = bls,
            transactions = txns,
            monthKey = billMonth
        )
    }
        .catch { emit(BillsComparisonSummary(todayIso = FormatUtils.todayIso(), activeMonthKey = FormatUtils.currentMonthKey())) }
        .conflate()
        .flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(
            viewModelScope,
            warmSharing,
            BillsComparisonSummary(todayIso = FormatUtils.todayIso(), activeMonthKey = FormatUtils.currentMonthKey())
        )

    private val _updateState = MutableStateFlow<UpdateUiState>(UpdateUiState.Idle)
    val updateState: StateFlow<UpdateUiState> = _updateState.asStateFlow()
    private var updateCheckJob: Job? = null
    private var updateDownloadJob: Job? = null
    private var installWatchdogJob: Job? = null

    private val _installLaunchRequests = MutableSharedFlow<Intent>(extraBufferCapacity = 4)
    val installLaunchRequests: SharedFlow<Intent> = _installLaunchRequests.asSharedFlow()

    private val _notices = MutableSharedFlow<SnackbarNotice>(extraBufferCapacity = 4)
    val notices: SharedFlow<SnackbarNotice> = _notices.asSharedFlow()

    private val _exportRequests = MutableSharedFlow<PendingFileExport>(extraBufferCapacity = 2)
    val exportRequests: SharedFlow<PendingFileExport> = _exportRequests.asSharedFlow()

    private val _statementPdfPreview = MutableStateFlow<StatementPdfPreviewState?>(null)
    val statementPdfPreview: StateFlow<StatementPdfPreviewState?> = _statementPdfPreview.asStateFlow()

    private val _excelReportPreview = MutableStateFlow<ExcelReportPreviewState?>(null)
    val excelReportPreview: StateFlow<ExcelReportPreviewState?> = _excelReportPreview.asStateFlow()

    @Volatile
    private var lastPendingExport: PendingFileExport? = null

    fun consumePendingExportFallback(): PendingFileExport? {
        val current = lastPendingExport
        lastPendingExport = null
        return current
    }

    private suspend fun requestSafExport(export: PendingFileExport) {
        lastPendingExport = export
        _exportRequests.emit(export)
    }

    val dashboardMetrics: StateFlow<DashboardMetrics> = combine(
        transactions,
        invoices,
        bills,
        savingsGoals,
        savingsLogs,
        pendingTransactions,
        selectedPeriod,
        selectedPastMonthKey,
        language
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val txns = values[0] as List<TransactionEntity>
        @Suppress("UNCHECKED_CAST")
        val invs = values[1] as List<InvoiceWithItems>
        @Suppress("UNCHECKED_CAST")
        val bls = values[2] as List<BillEntity>
        @Suppress("UNCHECKED_CAST")
        val goals = values[3] as List<SavingsGoalEntity>
        @Suppress("UNCHECKED_CAST")
        val logs = values[4] as List<SavingsLogEntity>
        @Suppress("UNCHECKED_CAST")
        val pendings = values[5] as List<PendingTransactionEntity>
        val period = values[6] as PeriodFilter
        val pastMonthKey = FormatUtils.resolvePastMonthKey(values[7] as String)
        val lang = values[8] as AppLanguage
        val recentLimit = devicePerformance.value.recentItemsLimit

        val today = FormatUtils.todayIso()
        var incomeDec = BigDecimal.ZERO
        var operatingIncomeDec = BigDecimal.ZERO
        var periodSavingsWithdrawalsDec = BigDecimal.ZERO
        var personalExpenseDec = BigDecimal.ZERO
        var periodDirectExpensesDec = BigDecimal.ZERO
        var periodBillsPaidDec = BigDecimal.ZERO
        var periodNetworkFeesDec = BigDecimal.ZERO
        var periodDependsSpentDec = BigDecimal.ZERO
        var periodHouseholdDec = BigDecimal.ZERO
        var periodSavingsOutflowDec = BigDecimal.ZERO
        var todayHouseholdDec = BigDecimal.ZERO
        var periodTransfersCount = 0
        var periodTransfersVolDec = BigDecimal.ZERO
        var periodBalanceSyncNetDec = BigDecimal.ZERO

        // Single-pass O(N) exact BigDecimal grouping by monthKey for drift-free charts, trends & past months
        val monthIncome = HashMap<String, BigDecimal>(12)
        val monthOperatingIncome = HashMap<String, BigDecimal>(12)
        val monthExpense = HashMap<String, BigDecimal>(12)
        val monthHousehold = HashMap<String, BigDecimal>(12)
        val monthPersonal = HashMap<String, BigDecimal>(12)
        val monthSavingsDep = HashMap<String, BigDecimal>(12)
        val monthSavingsWdr = HashMap<String, BigDecimal>(12)
        val monthTxnCount = HashMap<String, Int>(12)

        for (t in txns) {
            val amtDec = FinancialMathEngine.toSafeDecimal(t.amount)
            if (amtDec.signum() <= 0) continue

            val inPeriod = FormatUtils.isDateInPeriod(t.date, period, pastMonthKey)
            val flowKind = AutoAccountingEngine.classifyLedgerFlow(t)
            if (flowKind == tz.mengidata.app.data.accounting.LedgerFlowKind.WALLET_TRANSFER ||
                flowKind == tz.mengidata.app.data.accounting.LedgerFlowKind.BALANCE_SYNC
            ) {
                if (inPeriod) {
                    if (flowKind == tz.mengidata.app.data.accounting.LedgerFlowKind.WALLET_TRANSFER) {
                        if (!t.isIncome) {
                            periodTransfersCount++
                            periodTransfersVolDec = periodTransfersVolDec.add(amtDec)
                        }
                    } else {
                        periodBalanceSyncNetDec = if (t.isIncome) {
                            periodBalanceSyncNetDec.add(amtDec)
                        } else {
                            periodBalanceSyncNetDec.subtract(amtDec)
                        }
                    }
                }
                continue
            }

            val mKey = FormatUtils.monthKey(t.date)
            if (mKey.isNotEmpty()) {
                monthTxnCount[mKey] = (monthTxnCount[mKey] ?: 0) + 1
                when (flowKind) {
                    tz.mengidata.app.data.accounting.LedgerFlowKind.OPERATING_INCOME -> {
                        monthIncome[mKey] = (monthIncome[mKey] ?: BigDecimal.ZERO).add(amtDec)
                        monthOperatingIncome[mKey] = (monthOperatingIncome[mKey] ?: BigDecimal.ZERO).add(amtDec)
                    }
                    tz.mengidata.app.data.accounting.LedgerFlowKind.SAVINGS_WITHDRAWAL_IN -> {
                        monthIncome[mKey] = (monthIncome[mKey] ?: BigDecimal.ZERO).add(amtDec)
                        monthSavingsWdr[mKey] = (monthSavingsWdr[mKey] ?: BigDecimal.ZERO).add(amtDec)
                    }
                    tz.mengidata.app.data.accounting.LedgerFlowKind.HOUSEHOLD_OUT -> {
                        monthExpense[mKey] = (monthExpense[mKey] ?: BigDecimal.ZERO).add(amtDec)
                        monthHousehold[mKey] = (monthHousehold[mKey] ?: BigDecimal.ZERO).add(amtDec)
                    }
                    tz.mengidata.app.data.accounting.LedgerFlowKind.SAVINGS_DEPOSIT_OUT -> {
                        monthExpense[mKey] = (monthExpense[mKey] ?: BigDecimal.ZERO).add(amtDec)
                        monthSavingsDep[mKey] = (monthSavingsDep[mKey] ?: BigDecimal.ZERO).add(amtDec)
                    }
                    else -> {
                        monthExpense[mKey] = (monthExpense[mKey] ?: BigDecimal.ZERO).add(amtDec)
                        monthPersonal[mKey] = (monthPersonal[mKey] ?: BigDecimal.ZERO).add(amtDec)
                    }
                }
            }

            if (t.date == today && flowKind == tz.mengidata.app.data.accounting.LedgerFlowKind.HOUSEHOLD_OUT) {
                todayHouseholdDec = todayHouseholdDec.add(amtDec)
            }

            if (inPeriod) {
                when (flowKind) {
                    tz.mengidata.app.data.accounting.LedgerFlowKind.OPERATING_INCOME -> {
                        incomeDec = incomeDec.add(amtDec)
                        operatingIncomeDec = operatingIncomeDec.add(amtDec)
                    }
                    tz.mengidata.app.data.accounting.LedgerFlowKind.SAVINGS_WITHDRAWAL_IN -> {
                        incomeDec = incomeDec.add(amtDec)
                        periodSavingsWithdrawalsDec = periodSavingsWithdrawalsDec.add(amtDec)
                    }
                    tz.mengidata.app.data.accounting.LedgerFlowKind.HOUSEHOLD_OUT -> {
                        periodHouseholdDec = periodHouseholdDec.add(amtDec)
                    }
                    tz.mengidata.app.data.accounting.LedgerFlowKind.SAVINGS_DEPOSIT_OUT -> {
                        periodSavingsOutflowDec = periodSavingsOutflowDec.add(amtDec)
                    }
                    tz.mengidata.app.data.accounting.LedgerFlowKind.NETWORK_FEE_OUT -> {
                        personalExpenseDec = personalExpenseDec.add(amtDec)
                        periodNetworkFeesDec = periodNetworkFeesDec.add(amtDec)
                    }
                    tz.mengidata.app.data.accounting.LedgerFlowKind.DEPENDS_SPEND_OUT -> {
                        personalExpenseDec = personalExpenseDec.add(amtDec)
                        periodDependsSpentDec = periodDependsSpentDec.add(amtDec)
                    }
                    tz.mengidata.app.data.accounting.LedgerFlowKind.BILL_OUT -> {
                        personalExpenseDec = personalExpenseDec.add(amtDec)
                        periodBillsPaidDec = periodBillsPaidDec.add(amtDec)
                    }
                    tz.mengidata.app.data.accounting.LedgerFlowKind.DIRECT_EXPENSE_OUT -> {
                        personalExpenseDec = personalExpenseDec.add(amtDec)
                        periodDirectExpensesDec = periodDirectExpensesDec.add(amtDec)
                    }
                    tz.mengidata.app.data.accounting.LedgerFlowKind.WALLET_TRANSFER,
                    tz.mengidata.app.data.accounting.LedgerFlowKind.BALANCE_SYNC -> Unit
                }
            }
        }

        val income = FinancialMathEngine.roundNonNegativeMoney(incomeDec)
        val operatingIncome = FinancialMathEngine.roundNonNegativeMoney(operatingIncomeDec)
        val periodSavingsWithdrawals = FinancialMathEngine.roundNonNegativeMoney(periodSavingsWithdrawalsDec)
        val personalExpense = FinancialMathEngine.roundNonNegativeMoney(personalExpenseDec)
        val periodDirectExpenses = FinancialMathEngine.roundNonNegativeMoney(periodDirectExpensesDec)
        val periodBillsPaid = FinancialMathEngine.roundNonNegativeMoney(periodBillsPaidDec)
        val periodNetworkFees = FinancialMathEngine.roundNonNegativeMoney(periodNetworkFeesDec)
        val periodDependsSpent = FinancialMathEngine.roundNonNegativeMoney(periodDependsSpentDec)
        val periodHousehold = FinancialMathEngine.roundNonNegativeMoney(periodHouseholdDec)
        val periodSavingsOutflow = FinancialMathEngine.roundNonNegativeMoney(periodSavingsOutflowDec)
        val todayHousehold = FinancialMathEngine.roundNonNegativeMoney(todayHouseholdDec)
        val realOutflow = FinancialMathEngine.addMoney(personalExpense, periodHousehold)
        val totalOutflow = FinancialMathEngine.addAllMoney(personalExpense, periodHousehold, periodSavingsOutflow)

        val isAllTimePeriod = period == PeriodFilter.ALL
        val scopedInvs = if (isAllTimePeriod) {
            invs
        } else {
            invs.filter { inv ->
                val invDate = inv.invoice.issueDate.ifBlank { inv.invoice.createdAt.take(10) }
                FormatUtils.isDateInPeriod(invDate, period, pastMonthKey)
            }
        }
        val scopedBls = if (isAllTimePeriod) {
            bls
        } else {
            bls.filter { b ->
                val rawDate = when {
                    b.paid && b.paidDate.isNotBlank() -> b.paidDate
                    b.dueDate.isNotBlank() -> b.dueDate
                    else -> b.createdAt
                }
                val billDate = BillsComparisonEngine.normalizeDayIso(rawDate, today)
                FormatUtils.isDateInPeriod(billDate, period, pastMonthKey)
            }
        }

        val receivables = FinancialMathEngine.sumMoneyOf(scopedInvs) { if (!it.isDraft) it.balance else 0.0 }
        var unpaidBillsDec = BigDecimal.ZERO
        var overdueBillsCount = 0
        for (b in scopedBls) {
            if (!b.paid) {
                unpaidBillsDec = unpaidBillsDec.add(FinancialMathEngine.toSafeDecimal(b.amount))
                if (b.isOverdue) overdueBillsCount++
            }
        }
        val unpaidBillsTotal = FinancialMathEngine.roundNonNegativeMoney(unpaidBillsDec)

        val monthKeys = (-5..0).map { offset ->
            FormatUtils.monthKey(FormatUtils.addMonthsIso(today, offset))
        }
        val chart = monthKeys.map { key ->
            MonthlyChartPoint(
                label = FormatUtils.shortMonthLabel(key, lang),
                income = FinancialMathEngine.roundNonNegativeMoney(monthIncome[key] ?: BigDecimal.ZERO),
                expense = FinancialMathEngine.roundNonNegativeMoney(monthExpense[key] ?: BigDecimal.ZERO)
            )
        }

        val allTimeVaultSavings = FinancialMathEngine.sumMoneyOf(goals) { it.currentAmount }
        val totalVaultSavings = if (isAllTimePeriod) {
            allTimeVaultSavings
        } else {
            val activeGoalIds = goals.mapTo(HashSet()) { it.id }
            val periodLogs = logs.filter { log ->
                log.savingsId in activeGoalIds &&
                    FormatUtils.isDateInPeriod(log.date, period, pastMonthKey)
            }
            val dep = FinancialMathEngine.sumMoneyOf(periodLogs.filter { it.type != "withdraw" }) { it.amount }
            val wdr = FinancialMathEngine.sumMoneyOf(periodLogs.filter { it.type == "withdraw" }) { it.amount }
            FinancialMathEngine.subtractNonNegative(dep, wdr)
        }
        val totalSavingsTarget = FinancialMathEngine.sumMoneyOf(goals) { it.targetAmount }
        val spendingTrends = monthKeys.map { key ->
            val dep = FinancialMathEngine.roundNonNegativeMoney(monthSavingsDep[key] ?: BigDecimal.ZERO)
            val wdr = FinancialMathEngine.roundNonNegativeMoney(monthSavingsWdr[key] ?: BigDecimal.ZERO)
            MonthlyTrendPoint(
                monthKey = key,
                label = FormatUtils.shortMonthLabel(key, lang),
                householdBills = FinancialMathEngine.roundNonNegativeMoney(monthHousehold[key] ?: BigDecimal.ZERO),
                personalExpenses = FinancialMathEngine.roundNonNegativeMoney(monthPersonal[key] ?: BigDecimal.ZERO),
                savingsDeposited = dep,
                cumulativeSavings = FinancialMathEngine.subtractNonNegative(dep, wdr)
            )
        }

        val completedPastKeys = FormatUtils.completedPastMonthKeys(
            extraIsoDates = txns.map { it.date },
            minMonths = 12
        )
        val completedPastMonths = completedPastKeys.map { key ->
            val mInc = FinancialMathEngine.roundNonNegativeMoney(monthIncome[key] ?: BigDecimal.ZERO)
            val mOpInc = FinancialMathEngine.roundNonNegativeMoney(monthOperatingIncome[key] ?: BigDecimal.ZERO)
            val mSavWdr = FinancialMathEngine.roundNonNegativeMoney(monthSavingsWdr[key] ?: BigDecimal.ZERO)
            val mExp = FinancialMathEngine.roundNonNegativeMoney(monthPersonal[key] ?: BigDecimal.ZERO)
            val mHouse = FinancialMathEngine.roundNonNegativeMoney(monthHousehold[key] ?: BigDecimal.ZERO)
            val mSav = FinancialMathEngine.roundNonNegativeMoney(monthSavingsDep[key] ?: BigDecimal.ZERO)
            val mRealOut = FinancialMathEngine.addMoney(mExp, mHouse)
            val mOutflow = FinancialMathEngine.addAllMoney(mExp, mHouse, mSav)
            PastMonthSummary(
                monthKey = key,
                label = FormatUtils.monthYearLabel(key, lang),
                income = mInc,
                expense = mExp,
                householdBills = mHouse,
                savingsOutflow = mSav,
                netBalance = FinancialMathEngine.subtractMoney(mInc, mOutflow),
                operatingIncome = mOpInc,
                savingsWithdrawals = mSavWdr,
                realOutflow = mRealOut,
                realNetBalance = FinancialMathEngine.subtractMoney(mOpInc, mRealOut),
                transactionCount = monthTxnCount[key] ?: 0
            )
        }

        val activePeriodLabel = FormatUtils.periodDisplayLabel(period, lang, pastMonthKey)
        val displayedRecent = if (isAllTimePeriod) {
            txns.take(recentLimit)
        } else {
            txns.filter { FormatUtils.isDateInPeriod(it.date, period, pastMonthKey) }.take(recentLimit)
        }

        val scopedPendings = if (isAllTimePeriod) {
            pendings
        } else {
            pendings.filter { p ->
                val pDate = p.expectedDate.ifBlank { p.createdAt.take(10) }
                FormatUtils.isDateInPeriod(pDate, period, pastMonthKey)
            }
        }
        val pendingInList = scopedPendings.filter { it.isIncome }
        val pendingOutList = scopedPendings.filter { !it.isIncome }
        val openPendingInItems = pendingInList
            .filter { !it.isFullyPaid }
            .sortedBy { it.expectedDate }
        val pendingReceivables = FinancialMathEngine.sumMoneyOf(openPendingInItems) { it.remainingAmount }
        val pendingPayables = FinancialMathEngine.sumMoneyOf(pendingOutList.filter { !it.isFullyPaid }) { it.remainingAmount }
        val pendingIncomingTotal = FinancialMathEngine.sumMoneyOf(pendingInList) { it.safeTotalAmount }
        val pendingIncomingReceived = FinancialMathEngine.sumMoneyOf(pendingInList) { it.effectivePaidAmount }
        val pendingOutgoingPaid = FinancialMathEngine.sumMoneyOf(pendingOutList) { it.effectivePaidAmount }
        val pendingPaidSynced = FinancialMathEngine.addMoney(pendingIncomingReceived, pendingOutgoingPaid)

        DashboardMetrics(
            periodIncome = income,
            periodOperatingIncome = operatingIncome,
            periodSavingsWithdrawals = periodSavingsWithdrawals,
            periodExpense = personalExpense,
            periodDirectExpenses = periodDirectExpenses,
            periodBillsPaid = periodBillsPaid,
            periodNetworkFees = periodNetworkFees,
            periodDependsSpent = periodDependsSpent,
            periodHouseholdBills = periodHousehold,
            periodSavingsOutflow = periodSavingsOutflow,
            periodRealOutflow = realOutflow,
            periodTotalOutflow = totalOutflow,
            todayHouseholdBills = if (period == PeriodFilter.LAST_MONTHS) 0.0 else todayHousehold,
            netProfit = FinancialMathEngine.subtractMoney(income, totalOutflow),
            periodRealNet = FinancialMathEngine.subtractMoney(operatingIncome, realOutflow),
            periodTransfersCount = periodTransfersCount,
            periodTransfersVolume = FinancialMathEngine.roundNonNegativeMoney(periodTransfersVolDec),
            periodBalanceSyncNet = FinancialMathEngine.roundMoney(periodBalanceSyncNetDec),
            receivablesBalance = receivables,
            unpaidBillsTotal = unpaidBillsTotal,
            overdueBillsCount = overdueBillsCount,
            pendingReceivables = pendingReceivables,
            pendingPayables = pendingPayables,
            pendingPaidSynced = pendingPaidSynced,
            pendingIncomingTotal = pendingIncomingTotal,
            pendingIncomingReceived = pendingIncomingReceived,
            pendingIncomingCount = openPendingInItems.size,
            pendingIncomingItems = openPendingInItems,
            pendingOutgoingPaid = pendingOutgoingPaid,
            pendingOutgoingCount = pendingOutList.count { !it.isFullyPaid },
            totalSavings = totalVaultSavings,
            totalSavingsTarget = totalSavingsTarget,
            chartPoints = chart,
            spendingTrendPoints = spendingTrends,
            completedPastMonths = completedPastMonths,
            activePeriodLabel = activePeriodLabel,
            recentTransactions = displayedRecent
        )
    }
        .catch { emit(DashboardMetrics()) }
        .conflate()
        .flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(viewModelScope, warmSharing, DashboardMetrics())

    val walletSnapshot: StateFlow<WalletSnapshot> = combine(
        transactions,
        savingsGoals,
        savingsLogs,
        bills,
        invoices,
        pendingTransactions,
        selectedPeriod,
        selectedPastMonthKey
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val txns = values[0] as List<TransactionEntity>
        @Suppress("UNCHECKED_CAST")
        val goals = values[1] as List<SavingsGoalEntity>
        @Suppress("UNCHECKED_CAST")
        val logs = values[2] as List<SavingsLogEntity>
        @Suppress("UNCHECKED_CAST")
        val bls = values[3] as List<BillEntity>
        @Suppress("UNCHECKED_CAST")
        val invs = values[4] as List<InvoiceWithItems>
        @Suppress("UNCHECKED_CAST")
        val pendings = values[5] as List<PendingTransactionEntity>
        val period = values[6] as PeriodFilter
        val pastMonthKey = FormatUtils.resolvePastMonthKey(values[7] as String)
        WalletEngine.computeSnapshot(
            transactions = txns,
            savingsGoals = goals,
            savingsLogs = logs,
            bills = bls,
            invoices = invs,
            pendingTransactions = pendings,
            period = period,
            pastMonthKey = pastMonthKey
        )
    }
        .catch { emit(WalletSnapshot()) }
        .conflate()
        .flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(viewModelScope, warmSharing, WalletSnapshot())

    val detectedAccountsSummary: StateFlow<DetectedAccountsSummary> = AccountBalanceVault.accounts
        .map { list -> AccountAlertParser.summarize(list) }
        .catch { emit(DetectedAccountsSummary()) }
        .distinctUntilChanged()
        .stateIn(viewModelScope, warmSharing, DetectedAccountsSummary())

    val pendingIncomingAlerts: StateFlow<List<DetectedAccountBalance>> = AccountBalanceVault.pendingAlerts

    val autoSyncDetectedBalances: StateFlow<Boolean> = AccountBalanceVault.autoSyncToWallet

    private val _notificationListenerEnabled = MutableStateFlow(false)
    val notificationListenerEnabled: StateFlow<Boolean> = _notificationListenerEnabled.asStateFlow()

    private val _pendingSharedAlertText = MutableStateFlow<String?>(null)
    val pendingSharedAlertText: StateFlow<String?> = _pendingSharedAlertText.asStateFlow()

    val networkFeeSummary: StateFlow<NetworkFeeSummary> = combine(
        transactions,
        selectedPeriod,
        selectedPastMonthKey
    ) { txns, period, pastMonthKey ->
        NetworkFeeEngine.computeSummary(
            transactions = txns,
            period = period,
            pastMonthKey = FormatUtils.resolvePastMonthKey(pastMonthKey)
        )
    }
        .catch { emit(NetworkFeeSummary()) }
        .conflate()
        .flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(viewModelScope, warmSharing, NetworkFeeSummary())

    val zeroLossLedger: StateFlow<ZeroLossLedgerSummary> = combine(
        transactions,
        bills,
        invoices,
        savingsGoals,
        savingsLogs,
        pendingTransactions,
        settings,
        selectedPeriod,
        selectedPastMonthKey
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val txns = values[0] as List<TransactionEntity>
        @Suppress("UNCHECKED_CAST")
        val bls = values[1] as List<BillEntity>
        @Suppress("UNCHECKED_CAST")
        val invs = values[2] as List<InvoiceWithItems>
        @Suppress("UNCHECKED_CAST")
        val goals = values[3] as List<SavingsGoalEntity>
        @Suppress("UNCHECKED_CAST")
        val logs = values[4] as List<SavingsLogEntity>
        @Suppress("UNCHECKED_CAST")
        val pendings = values[5] as List<PendingTransactionEntity>
        val s = values[6] as BusinessSettingsEntity
        val period = values[7] as PeriodFilter
        val pastMonthKey = FormatUtils.resolvePastMonthKey(values[8] as String)
        AutoAccountingEngine.computeZeroLossSummary(
            transactions = txns,
            bills = bls,
            invoices = invs,
            savingsGoals = goals,
            savingsLogs = logs,
            pendingTransactions = pendings,
            currency = s.currency.ifBlank { "TZS" },
            period = period,
            pastMonthKey = pastMonthKey
        )
    }
        .catch { emit(ZeroLossLedgerSummary()) }
        .conflate()
        .flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(viewModelScope, warmSharing, ZeroLossLedgerSummary())

    val spendingAlertState: StateFlow<SpendingAlertState> = combine(
        dashboardMetrics,
        walletSnapshot,
        zeroLossLedger,
        selectedPeriod
    ) { metrics, wallet, ledger, period ->
        SpendingAlertEngine.evaluate(
            realOutflow = metrics.periodRealOutflow,
            operatingIncome = metrics.periodOperatingIncome,
            walletBalance = wallet.totalBalance,
            isTodayBillHigh = ledger.isTodayBillHigh,
            isPastMonthView = period == PeriodFilter.LAST_MONTHS
        )
    }
        .catch { emit(SpendingAlertState()) }
        .distinctUntilChanged()
        .stateIn(viewModelScope, warmSharing, SpendingAlertState())

    private val healthContextExtra: kotlinx.coroutines.flow.Flow<HealthExtraContext> = combine(
        walletSnapshot,
        detectedAccountsSummary,
        pendingIncomingAlerts,
        networkFeeSummary,
        deletedRecords,
        autoPhoneBackupEnabled,
        pinLockEnabled,
        biometricLockEnabled
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val pendingAlerts = values[2] as List<DetectedAccountBalance>
        @Suppress("UNCHECKED_CAST")
        val deleted = values[4] as List<DeletedRecordEntity>
        HealthExtraContext(
            wallet = values[0] as WalletSnapshot,
            detectedAccounts = values[1] as DetectedAccountsSummary,
            pendingAlertsCount = pendingAlerts.size,
            networkFees = values[3] as NetworkFeeSummary,
            deletedRecordsCount = deleted.size,
            autoBackup = values[5] as Boolean,
            pinOrBiometric = (values[6] as Boolean) || (values[7] as Boolean)
        )
    }

    private data class HealthExtraContext(
        val wallet: WalletSnapshot = WalletSnapshot(),
        val detectedAccounts: DetectedAccountsSummary = DetectedAccountsSummary(),
        val pendingAlertsCount: Int = 0,
        val networkFees: NetworkFeeSummary = NetworkFeeSummary(),
        val deletedRecordsCount: Int = 0,
        val autoBackup: Boolean = true,
        val pinOrBiometric: Boolean = false
    )

    val businessHealth: StateFlow<BusinessHealthReport> = combine(
        transactions,
        invoices,
        bills,
        savingsGoals,
        savingsLogs,
        categoryAnalytics,
        pendingTransactions,
        settings,
        selectedPeriod,
        selectedPastMonthKey,
        healthContextExtra
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val txns = values[0] as List<TransactionEntity>
        @Suppress("UNCHECKED_CAST")
        val invs = values[1] as List<InvoiceWithItems>
        @Suppress("UNCHECKED_CAST")
        val bls = values[2] as List<BillEntity>
        @Suppress("UNCHECKED_CAST")
        val goals = values[3] as List<SavingsGoalEntity>
        @Suppress("UNCHECKED_CAST")
        val logs = values[4] as List<SavingsLogEntity>
        val catReport = values[5] as CategoryAnalyticsReport
        @Suppress("UNCHECKED_CAST")
        val pendings = values[6] as List<PendingTransactionEntity>
        val s = values[7] as BusinessSettingsEntity
        val period = values[8] as PeriodFilter
        val pastMonthKey = FormatUtils.resolvePastMonthKey(values[9] as String)
        val extra = values[10] as HealthExtraContext
        BusinessHealthEngine.evaluate(
            transactions = txns,
            invoices = invs,
            bills = bls,
            savingsGoals = goals,
            categoryAnalytics = catReport,
            currency = s.currency.ifBlank { "TZS" },
            pendingTransactions = pendings,
            period = period,
            pastMonthKey = pastMonthKey,
            savingsLogs = logs,
            walletSnapshot = extra.wallet,
            detectedAccounts = extra.detectedAccounts,
            pendingAlertsCount = extra.pendingAlertsCount,
            networkFeeSummary = extra.networkFees,
            deletedRecordsCount = extra.deletedRecordsCount,
            autoPhoneBackupEnabled = extra.autoBackup,
            pinOrBiometricEnabled = extra.pinOrBiometric
        )
    }
        .catch { emit(BusinessHealthReport()) }
        .conflate()
        .flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(viewModelScope, warmSharing, BusinessHealthReport())

    val partyDirectory: StateFlow<List<PartySummary>> = combine(
        transactions,
        invoices,
        bills,
        savingsGoals,
        savingsLogs,
        pendingTransactions,
        selectedPeriod,
        selectedPastMonthKey
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val txns = values[0] as List<TransactionEntity>
        @Suppress("UNCHECKED_CAST")
        val invs = values[1] as List<InvoiceWithItems>
        @Suppress("UNCHECKED_CAST")
        val bls = values[2] as List<BillEntity>
        @Suppress("UNCHECKED_CAST")
        val goals = values[3] as List<SavingsGoalEntity>
        @Suppress("UNCHECKED_CAST")
        val logs = values[4] as List<SavingsLogEntity>
        @Suppress("UNCHECKED_CAST")
        val pendings = values[5] as List<PendingTransactionEntity>
        val period = values[6] as PeriodFilter
        val pastMonthKey = FormatUtils.resolvePastMonthKey(values[7] as String)
        if (period == PeriodFilter.ALL) {
            PartyDirectoryEngine.buildDirectory(txns, invs, bls, goals, logs, pendings)
        } else {
            val today = FormatUtils.todayIso()
            val scopedTxns = txns.filter { FormatUtils.isDateInPeriod(it.date, period, pastMonthKey) }
            val scopedInvs = invs.filter { inv ->
                val d = inv.invoice.issueDate.ifBlank { inv.invoice.createdAt.take(10) }
                FormatUtils.isDateInPeriod(d, period, pastMonthKey)
            }
            val scopedBls = bls.filter { b ->
                val raw = when {
                    b.paid && b.paidDate.isNotBlank() -> b.paidDate
                    b.dueDate.isNotBlank() -> b.dueDate
                    else -> b.createdAt
                }
                val d = BillsComparisonEngine.normalizeDayIso(raw, today)
                FormatUtils.isDateInPeriod(d, period, pastMonthKey)
            }
            val scopedLogs = logs.filter { FormatUtils.isDateInPeriod(it.date, period, pastMonthKey) }
            val scopedPendings = pendings.filter { p ->
                val d = p.expectedDate.ifBlank { p.createdAt.take(10) }
                FormatUtils.isDateInPeriod(d, period, pastMonthKey)
            }
            PartyDirectoryEngine.buildDirectory(scopedTxns, scopedInvs, scopedBls, goals, scopedLogs, scopedPendings)
        }
    }
        .catch { emit(emptyList()) }
        .conflate()
        .flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(viewModelScope, warmSharing, emptyList())

    val phoneStorageStatus: StateFlow<PhoneStorageStatus> = repository.phoneStorageStatusFlow

    val hasSafetySnapshot: StateFlow<Boolean> = phoneStorageStatus
        .map { it.hasAnyBackup }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    fun refreshStorageStatus() {
        launchSafe {
            val status = repository.refreshStorageStatusAsync()
            val snapshot = withContext(Dispatchers.IO) {
                notificationManager.getPermissionsSnapshot(status.hasAnyBackup)
            }
            _phonePermissions.value = snapshot
        }
    }

    fun refreshPhonePermissions() {
        val hasBackup = phoneStorageStatus.value.hasAnyBackup
        launchSafe(Dispatchers.IO) {
            _phonePermissions.value = notificationManager.getPermissionsSnapshot(hasBackup)
        }
    }

    fun dismissLargeBillWarningPopup() {
        warningDismissJob?.cancel()
        _largeBillWarningPopup.value = null
    }

    fun triggerLargeBillWarning(
        billName: String,
        amount: Double,
        category: String = "Bili",
        forceForTest: Boolean = false
    ) {
        val threshold = prefs.largeBillThreshold.value
        val cur = settings.value.currency.ifBlank { "TZS" }
        val cleanName = billName.ifBlank { tr(language.value, "Bili Kubwa", "Large Bill") }
        val cleanCategory = category.ifBlank { tr(language.value, "Bili", "Bill") }
        val posted = notificationManager.notifyLargeBillWarning(
            billName = cleanName,
            amount = amount,
            threshold = threshold,
            category = cleanCategory,
            currency = cur,
            language = language.value
        )
        if (forceForTest && !posted) {
            emitNotice(
                tr(
                    language.value,
                    "Washa ruhusa ya Taarifa za Simu (POST_NOTIFICATIONS) kwanza.",
                    "Please grant POST_NOTIFICATIONS permission first."
                )
            )
        }
    }

    private var lastUpdateInfo: UpdateInfo? = null
    private var lastVerifiedApkPath: String? = null
    private var directFallbackAttempted: Boolean = false

    private var lastResumeRefreshMs: Long = 0L

    init {
        launchSafe {
            runCatching {
                val app = getApplication<Application>()
                withContext(Dispatchers.IO) {
                    runCatching {
                        val hw = DevicePerformanceEngine.captureHardwareSnapshot(app)
                        activeWindowRefreshHz = hw.refreshRateHz
                        val initialProfile = DevicePerformanceEngine.resolveProfile(hw, prefs.performanceMode.value)
                        val dbTuning = runCatching {
                            database.applyPerformancePragmas(
                                cacheKb = initialProfile.sqliteCacheKb,
                                mmapBytes = initialProfile.sqliteMmapBytes,
                                tempInMemory = initialProfile.sqliteTempInMemory
                            )
                        }.getOrNull()
                        if (dbTuning != null) {
                            lastAppliedSqlTierKey = "${initialProfile.resolvedTier.name}_${initialProfile.sqliteCacheKb}_${initialProfile.sqliteMmapBytes}_${initialProfile.sqliteTempInMemory}"
                            _deviceTelemetry.value = hw.copy(
                                dbQueryLatencyMs = dbTuning.queryLatencyMs,
                                totalDbRows = dbTuning.totalRows
                            )
                        } else {
                            _deviceTelemetry.value = hw
                        }
                    }
                    runCatching {
                        _appBiometricStatus.value = AppBiometricAuthenticator.getStatus(app)
                    }
                    runCatching {
                        val guardStatus = UninstallProtectionManager.getStatus(app)
                        _uninstallGuardStatus.value = guardStatus
                        _uninstallProtectionActive.value = guardStatus.isProtected
                        _biometricAvailability.value = guardStatus.biometricAvailability
                    }
                    runCatching {
                        _phonePermissions.value = notificationManager.getPermissionsSnapshot(storageVaultReady = false)
                    }
                    _copyrightIntegrity.value = runCatching {
                        CopyrightVault.verifyIntegrity(app)
                    }.getOrDefault(CopyrightIntegrityReport())
                    runCatching { notificationManager.ensureNotificationChannels() }
                    runCatching { EveningReminderScheduler.scheduleDailyEveningReminder(app) }
                    runCatching {
                        AccountBalanceVault.ensureInitialized(app)
                        _notificationListenerEnabled.value = BankMobileMoneyNotificationService.isListenerEnabled(app)
                    }
                }
                // Notify immediately when new Bank/Mobile Money alerts arrive — NEVER silently auto-add amounts
                launchSafe(Dispatchers.IO) {
                    var lastHandledTimestamp = 0L
                    AccountBalanceVault.lastDetectedAlert.collect { alert ->
                        if (alert != null && alert.updatedAtMillis > lastHandledTimestamp && alert.sourceLabel == "auto_notification") {
                            lastHandledTimestamp = alert.updatedAtMillis
                            val cur = settings.value.currency.ifBlank { "TZS" }
                            val lang = language.value
                            val balText = FormatUtils.formatMoney(alert.balance, alert.currency.ifBlank { cur })
                            emitNotice(
                                tr(
                                    lang,
                                    "Kitu kipya kimeingia (${alert.displayName}: $balText). Fungua Wallet kuthibitisha au kupuuza.",
                                    "New arrival (${alert.displayName}: $balText). Open Wallet to approve or dismiss."
                                )
                            )
                        }
                    }
                }
                // Continuously re-tune SQLite PRAGMAs whenever Android OS shifts device tier
                // (e.g., Battery Saver toggled, thermal throttle triggered/cleared, or RAM state changed)
                launchSafe(Dispatchers.IO) {
                    devicePerformance.collect { profile ->
                        val tierKey = "${profile.resolvedTier.name}_${profile.sqliteCacheKb}_${profile.sqliteMmapBytes}_${profile.sqliteTempInMemory}"
                        if (tierKey != lastAppliedSqlTierKey) {
                            val tuned = runCatching {
                                database.applyPerformancePragmas(
                                    cacheKb = profile.sqliteCacheKb,
                                    mmapBytes = profile.sqliteMmapBytes,
                                    tempInMemory = profile.sqliteTempInMemory
                                )
                            }.getOrNull()
                            if (tuned != null) {
                                lastAppliedSqlTierKey = tierKey
                                val current = _deviceTelemetry.value
                                if (current.dbQueryLatencyMs != tuned.queryLatencyMs ||
                                    current.totalDbRows != tuned.totalRows
                                ) {
                                    _deviceTelemetry.value = current.copy(
                                        dbQueryLatencyMs = tuned.queryLatencyMs,
                                        totalDbRows = tuned.totalRows
                                    )
                                }
                            }
                        }
                    }
                }
                val autoRestored = runCatching { repository.ensureInitialized() }.getOrDefault(false)
                // Enforce Tanzanian Shilling (TSh TZ) if any legacy non-TZS currency was previously stored
                runCatching {
                    val savedSettings = repository.settingsFlow.first()
                    if (!savedSettings.currency.equals("TZS", ignoreCase = true)) {
                        repository.saveSettings(savedSettings.copy(currency = "TZS"))
                    }
                }
                refreshStorageStatus()
                refreshSystemHealth()
                refreshSavedPublicPdfs()
                if (autoRestored) {
                    emitNotice(
                        tr(
                            language.value,
                            "Data zako zote zimerejeshwa kiotomatiki kutoka hifadhi ya simu!",
                            "All your records were automatically restored from phone storage!"
                        )
                    )
                }
                // Automatically check due bills, unpaid bills & pending transactions once per day
                val todayIso = FormatUtils.todayIso()
                if (prefs.shouldRunDailyDueReminder(todayIso)) {
                    withContext(Dispatchers.IO) {
                        val currentBills = runCatching { repository.billsFlow.first() }.getOrDefault(emptyList())
                        val currentInvoices = runCatching { repository.invoicesFlow.first() }.getOrDefault(emptyList())
                        val currentPending = runCatching { repository.pendingTransactionsFlow.first() }.getOrDefault(emptyList())
                        val currentSettings = runCatching { repository.settingsFlow.first() }.getOrDefault(BusinessSettingsEntity())
                        val cur = currentSettings.currency.ifBlank { "TZS" }
                        runCatching {
                            notificationManager.runSmartDueReminders(
                                bills = currentBills,
                                invoices = currentInvoices,
                                currency = cur,
                                language = language.value
                            )
                        }
                        if (currentPending.isNotEmpty()) {
                            runCatching {
                                notificationManager.notifyPendingTransactionsReminder(
                                    pendingItems = currentPending,
                                    currency = cur,
                                    language = language.value
                                )
                            }
                        }
                    }
                }
                if (prefs.shouldAutoCheckUpdates()) {
                    checkForUpdates(silentIfUpToDate = true, autoDownload = true)
                }
            }
        }
        launchSafe {
            UpdateInstallEventBus.events.collect { event ->
                when (event) {
                    is InstallResultEvent.PendingUserAction -> {
                        installWatchdogJob?.cancel()
                        installWatchdogJob = null
                        val info = lastUpdateInfo
                        val apkPath = event.cachedApkPath ?: lastVerifiedApkPath
                        if (apkPath != null) lastVerifiedApkPath = apkPath
                        if (info != null) {
                            _updateState.value = UpdateUiState.Installing(info, apkPath)
                        }
                        // Launch Android's confirmation sheet directly from the foreground Activity
                        // so Android 14/15/16 Background Activity Launch (BAL) never drops it.
                        _installLaunchRequests.tryEmit(event.confirmIntent)
                    }
                    is InstallResultEvent.Success -> {
                        installWatchdogJob?.cancel()
                        installWatchdogJob = null
                        val version = lastUpdateInfo?.version ?: updateManager.currentVersionName
                        lastVerifiedApkPath = null
                        _updateState.value = UpdateUiState.Success(version)
                        emitNotice(tr(language.value, "Sasisho limesakinishwa kikamilifu.", "Update installed successfully."))
                    }
                    is InstallResultEvent.Failure -> {
                        installWatchdogJob?.cancel()
                        installWatchdogJob = null
                        val apkPath = event.cachedApkPath ?: lastVerifiedApkPath
                        if (apkPath != null) lastVerifiedApkPath = apkPath

                        if (event.shouldFallbackToDirectInstaller &&
                            !directFallbackAttempted &&
                            !apkPath.isNullOrBlank() &&
                            File(apkPath).exists()
                        ) {
                            directFallbackAttempted = true
                            val info = lastUpdateInfo
                            if (info != null) {
                                _updateState.value = UpdateUiState.Installing(info, apkPath)
                            }
                            runCatching {
                                _installLaunchRequests.tryEmit(updateManager.buildDirectApkInstallIntent(File(apkPath)))
                            }.onFailure {
                                _updateState.value = UpdateUiState.Error(
                                    message = event.reason,
                                    retryInfo = lastUpdateInfo,
                                    cachedApkPath = apkPath
                                )
                            }
                        } else if (event.isSignatureConflict) {
                            handleSignatureConflictRecovery(
                                reason = event.reason,
                                apkPath = apkPath,
                                info = lastUpdateInfo
                            )
                        } else {
                            _updateState.value = UpdateUiState.Error(
                                message = event.reason,
                                retryInfo = lastUpdateInfo,
                                cachedApkPath = apkPath?.takeIf { File(it).exists() }
                            )
                        }
                    }
                }
            }
        }
    }

    // --- UI Preferences ---

    fun setThemeMode(mode: ThemeMode) = prefs.setThemeMode(mode)

    fun setDynamicColorEnabled(enabled: Boolean) = prefs.setDynamicColorEnabled(enabled)

    fun setHighContrastEnabled(enabled: Boolean) = prefs.setHighContrastEnabled(enabled)

    fun setLanguage(lang: AppLanguage) = prefs.setLanguage(lang)

    fun toggleLanguage() = prefs.toggleLanguage()

    fun setSelectedPeriod(period: PeriodFilter) {
        val safePeriod = when (period) {
            PeriodFilter.DAY,
            PeriodFilter.WEEK,
            PeriodFilter.MONTH,
            PeriodFilter.LAST_MONTHS -> period
            PeriodFilter.MONTHS_6,
            PeriodFilter.YEAR,
            PeriodFilter.ALL -> PeriodFilter.MONTH
        }
        if (safePeriod == PeriodFilter.LAST_MONTHS) {
            val resolved = FormatUtils.resolvePastMonthKey(_selectedPastMonthKey.value)
            _selectedPastMonthKey.value = resolved
            _selectedBillMonthKey.value = resolved
        } else {
            _selectedBillMonthKey.value = FormatUtils.currentMonthKey()
        }
        _selectedPeriod.value = safePeriod
    }

    fun setSelectedPastMonthKey(monthKey: String) {
        val resolved = FormatUtils.resolvePastMonthKey(monthKey)
        _selectedPastMonthKey.value = resolved
        _selectedBillMonthKey.value = resolved
        _selectedPeriod.value = PeriodFilter.LAST_MONTHS
    }

    fun setPrivacyMaskEnabled(enabled: Boolean) = prefs.setPrivacyMaskEnabled(enabled)

    fun togglePrivacyMask() = prefs.togglePrivacyMask()

    fun unlockWithPin(pin: String): Boolean {
        val ok = prefs.verifyAppPin(pin)
        if (ok) _isAppUnlocked.value = true
        return ok
    }

    fun unlockWithBiometricSuccess() {
        _isAppUnlocked.value = true
    }

    fun suppressAutoLockTemporarily(durationMs: Long = 20_000L) {
        autoLockSuppressedUntilMillis = System.currentTimeMillis() + durationMs
    }

    fun onAppBackgrounded(isChangingConfigurations: Boolean) {
        if (isChangingConfigurations) return
        if (prefs.pinLockEnabled.value || prefs.biometricLockEnabled.value) {
            backgroundedAtMillis = System.currentTimeMillis()
        } else {
            backgroundedAtMillis = 0L
        }
    }

    fun onAppForegrounded() {
        val bgAt = backgroundedAtMillis
        backgroundedAtMillis = 0L
        if (bgAt <= 0L) return
        val now = System.currentTimeMillis()
        if (now < autoLockSuppressedUntilMillis) return
        if ((prefs.pinLockEnabled.value || prefs.biometricLockEnabled.value) && now - bgAt >= 2_000L) {
            _isAppUnlocked.value = false
        }
    }

    fun lockAppNow() {
        if (prefs.pinLockEnabled.value || prefs.biometricLockEnabled.value) {
            _isAppUnlocked.value = false
        }
    }

    fun refreshAppBiometricStatus() {
        _appBiometricStatus.value = AppBiometricAuthenticator.getStatus(getApplication())
    }

    fun setBiometricLockEnabled(enabled: Boolean) {
        prefs.setBiometricLockEnabled(enabled)
        if (enabled) {
            _isAppUnlocked.value = true
            emitNotice(
                tr(
                    language.value,
                    "Ulinzi wa Biometric (Alama ya Kidole / Uso) umewashwa kulinda data za fedha.",
                    "Biometric App Lock enabled to secure your financial data."
                )
            )
        } else {
            if (!prefs.pinLockEnabled.value) {
                _isAppUnlocked.value = true
            }
            emitNotice(
                tr(
                    language.value,
                    "Ulinzi wa Biometric wa kufungua programu umezimwa.",
                    "Biometric App Lock disabled."
                )
            )
        }
    }

    fun setupAppPin(pin: String): Boolean {
        val saved = prefs.saveAppPin(pin)
        if (saved) {
            _isAppUnlocked.value = true
            emitNotice(tr(language.value, "Namba ya siri ya ulinzi imewekwa salama.", "Security PIN enabled."))
        }
        return saved
    }

    fun disableAppPin() {
        prefs.clearAppPin()
        if (!prefs.biometricLockEnabled.value) {
            _isAppUnlocked.value = true
        }
        emitNotice(tr(language.value, "Kufunga kwa namba ya siri kumezimwa.", "PIN lock disabled."))
    }

    fun refreshUninstallProtectionStatus() {
        val app = getApplication<Application>()
        var status = UninstallProtectionManager.getStatus(app)
        if (status.isDeviceOwner && !status.isDeviceOwnerUninstallBlocked && prefs.uninstallProtectionPreferred.value) {
            UninstallProtectionManager.enforceDeviceOwnerUninstallBlock(app, blocked = true)
            status = UninstallProtectionManager.getStatus(app)
        }
        // Automatically arm preference if user turned on Android System Accessibility Guard or Device Admin
        if (status.isAccessibilityGuardActive || status.isDeviceAdminActive || status.isDeviceOwnerUninstallBlocked) {
            if (!prefs.uninstallProtectionPreferred.value) {
                prefs.setUninstallProtectionPreferred(true)
            }
        }
        _uninstallGuardStatus.value = status
        _uninstallProtectionActive.value = status.isProtected
        _biometricAvailability.value = status.biometricAvailability
    }

    fun markUninstallProtectionArmed() {
        prefs.setUninstallProtectionPreferred(true)
        UninstallGuardSession.revokeTemporaryUnlock()
        refreshUninstallProtectionStatus()
    }

    fun enableDeviceOwnerUninstallBlockAfterFingerprint(): Boolean {
        val app = getApplication<Application>()
        val locked = UninstallProtectionManager.enforceDeviceOwnerUninstallBlock(app, blocked = true)
        if (locked) {
            prefs.setUninstallProtectionPreferred(true)
            UninstallGuardSession.revokeTemporaryUnlock()
            refreshUninstallProtectionStatus()
            emitNotice(
                tr(
                    language.value,
                    "Device Owner: Kuondoa app kumezuiwa kabisa kwenye mfumo wa Android.",
                    "Device Owner: App uninstallation is now permanently blocked by Android."
                )
            )
        }
        return locked
    }

    fun deactivateUninstallProtectionAfterFingerprint(
        notifyUser: Boolean = true,
        clearDeviceOwnerForUninstall: Boolean = false
    ): Boolean {
        val app = getApplication<Application>()
        UninstallGuardSession.grantTemporaryUnlock(45_000L)
        val removed = UninstallProtectionManager.releaseProtectionAfterFingerprint(
            context = app,
            clearDeviceOwnerForUninstall = clearDeviceOwnerForUninstall
        )
        prefs.setUninstallProtectionPreferred(false)
        refreshUninstallProtectionStatus()
        if (notifyUser) {
            emitNotice(
                tr(
                    language.value,
                    "Alama ya kidole imethibitishwa. Ulinzi wa kuondoa app umezimwa kwa sekunde 45.",
                    "Fingerprint verified. Uninstall guard unlocked."
                )
            )
        }
        return removed
    }

    fun emitSecurityNotice(message: String) {
        emitNotice(message)
    }

    // --- Smart Auto-Entry & Transactions ---

    fun saveSmartAutoEntry(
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
    ) {
        launchSafe {
            val classification = AutoAccountingEngine.classifyText(
                description = description.trim(),
                party = party.trim()
            )
            val savedAsPending = isPending || (overrideBucket == null && classification.isPending)
            val bucket = repository.saveSmartAutoEntry(
                description = description,
                amount = amount,
                party = party,
                method = method,
                date = date,
                overrideBucket = overrideBucket,
                markBillPaid = markBillPaid,
                isPending = isPending,
                partialPaidAmount = partialPaidAmount,
                expectedDate = expectedDate
            )
            refreshStorageStatus()
            val cur = settings.value.currency.ifBlank { "TZS" }
            val lang = language.value
            val label = bucket.label(lang)
            val threshold = prefs.largeBillThreshold.value
            if (savedAsPending) {
                EveningReminderScheduler.scheduleDailyEveningReminder(getApplication())
                val cleanPaid = partialPaidAmount.coerceIn(0.0, amount.coerceAtLeast(0.0))
                val remaining = (amount - cleanPaid).coerceAtLeast(0.0)
                val paidStr = FormatUtils.formatMoney(cleanPaid, cur)
                val remStr = FormatUtils.formatMoney(remaining, cur)
                val noticeMsg = if (cleanPaid > 0.005) {
                    tr(
                        lang,
                        "Muamala unaosubiri ($label) umehifadhiwa! Kiasi $paidStr kimesawazishwa na mfumo mzima · Bado $remStr.",
                        "Pending entry ($label) saved! $paidStr auto-synced across the system · Remaining $remStr."
                    )
                } else {
                    tr(
                        lang,
                        "Muamala unaosubiri ($label) umehifadhiwa na unafuatiliwa ($remStr).",
                        "Pending entry ($label) saved and tracked ($remStr)."
                    )
                }
                emitNotice(noticeMsg)
            } else {
                if ((bucket == AutoBucket.HOUSEHOLD_BILL || bucket == AutoBucket.EXPENSE) && amount >= threshold) {
                    triggerLargeBillWarning(
                        billName = description.ifBlank { label },
                        amount = amount,
                        category = label
                    )
                }
                emitNotice(
                    tr(
                        lang,
                        "Imehifadhiwa kiotomatiki kama: $label",
                        "Auto-saved under: $label"
                    )
                )
            }
        }
    }

    fun reconcileLedgerNow() {
        launchSafe {
            val repaired = maintenanceMutex.withLock {
                val count = repository.reconcileLedgerIntegrity()
                withContext(Dispatchers.IO) {
                    repository.persistSafetySnapshot()
                }
                count
            }
            refreshStorageStatus()
            refreshSystemHealth()
            val msg = if (repaired > 0) {
                tr(
                    language.value,
                    "Hesabu $repaired zimesawazishwa! 0% upotevu.",
                    "Reconciled $repaired entries! 0% loss verified."
                )
            } else {
                tr(
                    language.value,
                    "Hesabu zote zipo sawa — hakuna pesa iliyopotea!",
                    "All accounts balanced — zero missing entries!"
                )
            }
            emitNotice(msg)
        }
    }

    fun saveTransaction(txn: TransactionEntity, feeAmount: Double? = null) {
        launchSafe {
            val isNewPersonal = txn.id.isBlank() &&
                !txn.isIncome &&
                AutoAccountingEngine.isPersonalExpenseCandidate(txn)
            val preDependsBalance = if (isNewPersonal) walletSnapshot.value.dependsBalance else 0.0
            val appliedFee = repository.saveTransaction(txn, feeAmount = feeAmount)
            refreshStorageStatus()
            val cur = settings.value.currency.ifBlank { "TZS" }
            if (!txn.isIncome && txn.amount >= prefs.largeBillThreshold.value) {
                triggerLargeBillWarning(
                    billName = txn.description.ifBlank { txn.category },
                    amount = txn.amount,
                    category = txn.category
                )
            } else {
                notificationManager.notifyTransactionSaved(txn, cur, language.value)
            }
            val feeNote = if (appliedFee > 0.005) {
                " (+${tr(language.value, "Makato Auto", "Auto Fee")}: ${FormatUtils.formatMoney(appliedFee, cur)})"
            } else {
                ""
            }
            val noticeMsg = when {
                isNewPersonal && (AutoAccountingEngine.isDependsMethod(txn.method) || preDependsBalance >= txn.amount - 0.005) -> {
                    tr(
                        language.value,
                        "Imekatwa kwenye Depends (${FormatUtils.formatMoney(txn.amount, cur)}) — Wallet haijakatwa.",
                        "Deducted from Depends (${FormatUtils.formatMoney(txn.amount, cur)}) — Wallet untouched."
                    )
                }
                isNewPersonal && preDependsBalance > 0.005 -> {
                    tr(
                        language.value,
                        "Depends imekatwa (${FormatUtils.formatCompactMoney(preDependsBalance, cur)}) na ziada kwenye Wallet$feeNote.",
                        "Deducted ${FormatUtils.formatCompactMoney(preDependsBalance, cur)} from Depends and remainder from Wallet$feeNote."
                    )
                }
                else -> tr(language.value, "Muamala umehifadhiwa$feeNote.", "Transaction saved$feeNote.")
            }
            emitNotice(noticeMsg)
        }
    }

    fun deleteTransaction(id: String) {
        launchSafe {
            val deletedBundle = repository.deleteTransactionBundle(id)
            val primary = deletedBundle.firstOrNull() ?: return@launchSafe
            val isWalletTransfer = AutoAccountingEngine.isWalletTransfer(primary)
            emitNotice(
                message = if (isWalletTransfer) {
                    tr(language.value, "Imefutwa — pesa imerudishwa kwenye Wallet.", "Deleted — funds returned to Wallet.")
                } else {
                    tr(language.value, "Muamala umefutwa.", "Transaction deleted.")
                },
                undoLabel = tr(language.value, "Tendua", "Undo"),
                onUndo = {
                    launchSafe {
                        if (deletedBundle.size > 1) {
                            repository.restoreTransactionsBundle(deletedBundle)
                        } else {
                            repository.saveTransaction(primary)
                        }
                        emitNotice(tr(language.value, "Imetenduliwa.", "Restored."))
                    }
                }
            )
        }
    }

    // --- Invoices ---

    suspend fun generateNextInvoiceNumber(): String = repository.nextInvoiceNumber()

    fun saveInvoice(invoice: InvoiceEntity, items: List<InvoiceItemEntity>) {
        launchSafe {
            val lang = language.value
            val currentSettings = settings.value
            val savedInvoice = repository.saveInvoice(invoice, items)
            val savedItems = items.mapIndexed { idx, item ->
                item.copy(invoiceId = savedInvoice.id, position = idx)
            }
            withContext(Dispatchers.IO) {
                runCatching {
                    val safeNumber = savedInvoice.number.ifBlank { "INV" }.replace(Regex("[^A-Za-z0-9_-]"), "_")
                    val prefix = if (lang == AppLanguage.EN) "Invoice" else "Ankara"
                    val filename = "${prefix}_$safeNumber.pdf"
                    val pdfBytes = InvoicePdfGenerator.generatePdfBytes(
                        InvoiceWithItems(invoice = savedInvoice, items = savedItems),
                        currentSettings,
                        lang
                    )
                    if (pdfBytes.isNotEmpty()) {
                        repository.savePdfToPublicDocuments(filename, pdfBytes)
                    }
                }
            }
            refreshStorageStatus()
            refreshSavedPublicPdfs()
            val total = savedItems.sumOf { it.lineTotal }
            notificationManager.notifyInvoiceEvent(
                invoiceNumber = savedInvoice.number,
                clientName = savedInvoice.customerName,
                amount = total,
                currency = currentSettings.currency.ifBlank { "TZS" },
                language = lang,
                isPayment = false
            )
            val msg = tr(
                lang,
                "Ankara (${savedInvoice.number}) imehifadhiwa kikamilifu pamoja na nakala ya PDF!",
                "Invoice (${savedInvoice.number}) and its PDF copy saved!"
            )
            showToastSafe(msg)
            emitNotice(msg)
        }
    }

    fun markInvoicePaid(invoiceId: String, walletChannel: String = "M-Pesa") {
        launchSafe {
            val lang = language.value
            val currentSettings = settings.value
            val cur = currentSettings.currency.ifBlank { "TZS" }
            val normalizedChannel = FormatUtils.normalizePaymentMethod(walletChannel)
            val before = repository.markInvoicePaid(invoiceId, normalizedChannel) ?: return@launchSafe
            val paidInvoice = before.invoice.copy(
                state = "issued",
                amountPaid = before.total,
                paidDate = FormatUtils.todayIso(),
                updatedAt = FormatUtils.nowIsoTimestamp()
            )
            val paidItem = InvoiceWithItems(invoice = paidInvoice, items = before.orderedItems)
            // Automatically archive the Paid Invoice as a permanent PDF document on device
            withContext(Dispatchers.IO) {
                runCatching {
                    val safeNumber = paidInvoice.number.ifBlank { "INV" }.replace(Regex("[^A-Za-z0-9_-]"), "_")
                    val prefix = if (lang == AppLanguage.EN) "Invoice" else "Ankara"
                    val filename = "${prefix}_${safeNumber}_PAID.pdf"
                    val pdfBytes = InvoicePdfGenerator.generatePdfBytes(paidItem, currentSettings, lang)
                    if (pdfBytes.isNotEmpty()) {
                        repository.savePdfToPublicDocuments(filename, pdfBytes)
                    }
                }
            }
            refreshStorageStatus()
            refreshSavedPublicPdfs()
            val split = paidItem.labourSplit
            val channelLabel = FormatUtils.localizedMethod(normalizedChannel, lang)
            notificationManager.notifyInvoiceEvent(
                invoiceNumber = paidInvoice.number,
                clientName = paidInvoice.customerName,
                amount = split.recognizedIncomeAmountPaid,
                currency = cur,
                language = lang,
                isPayment = true
            )
            val msg = when {
                !split.hasLabourItems -> tr(
                    lang,
                    "Ankara ya vifaa vya mteja imehifadhiwa Imelipwa (0 $cur imeingia Wallet — hakuna Labour Charge). Imebaki kama Nyaraka ya Kumbukumbu.",
                    "Client-materials invoice marked Paid (0 $cur credited to Wallet — no Labour Charge). Archived as permanent Document."
                )
                split.hasBothMaterialAndLabour -> tr(
                    lang,
                    "Imelipwa! Labour Charge (${FormatUtils.formatCompactMoney(split.netLabourTotal, cur)}) imeingia moja kwa moja kwenye Wallet ($channelLabel). Vifaa vya mteja vimetengwa.",
                    "Paid! Labour Charge (${FormatUtils.formatCompactMoney(split.netLabourTotal, cur)}) went straight to Wallet ($channelLabel). Client materials excluded."
                )
                else -> tr(
                    lang,
                    "Imelipwa! Labour Charge (${FormatUtils.formatCompactMoney(split.recognizedIncomeAmountPaid, cur)}) imeingia moja kwa moja kwenye Wallet ($channelLabel). Ankara imebaki kama Nyaraka ya Kumbukumbu.",
                    "Paid! Labour Charge (${FormatUtils.formatCompactMoney(split.recognizedIncomeAmountPaid, cur)}) went straight to Wallet ($channelLabel). Invoice archived as permanent Document."
                )
            }
            emitNotice(
                message = msg,
                undoLabel = tr(lang, "Tendua", "Undo"),
                onUndo = {
                    launchSafe {
                        repository.saveInvoice(before.invoice, before.orderedItems)
                        emitNotice(tr(language.value, "Imetenduliwa.", "Restored."))
                    }
                }
            )
        }
    }

    fun markInvoiceUnpaid(invoiceId: String) {
        launchSafe {
            repository.markInvoiceUnpaid(invoiceId)
            emitNotice(tr(language.value, "Ankara imerudishwa inadaiwa.", "Invoice marked unpaid."))
        }
    }

    fun recordInvoicePayment(
        invoiceId: String,
        addedAmount: Double,
        walletChannel: String = "M-Pesa"
    ) {
        launchSafe {
            val lang = language.value
            val currentSettings = settings.value
            val cur = currentSettings.currency.ifBlank { "TZS" }
            val normalizedChannel = FormatUtils.normalizePaymentMethod(walletChannel)
            val before = repository.recordInvoicePayment(invoiceId, addedAmount, normalizedChannel) ?: return@launchSafe
            val newPaid = (before.invoice.amountPaid + addedAmount).coerceAtMost(before.total)
            val updatedItem = InvoiceWithItems(
                invoice = before.invoice.copy(
                    state = "issued",
                    amountPaid = newPaid,
                    paidDate = FormatUtils.todayIso()
                ),
                items = before.orderedItems
            )
            if (updatedItem.isPaid) {
                withContext(Dispatchers.IO) {
                    runCatching {
                        val safeNumber = updatedItem.invoice.number.ifBlank { "INV" }.replace(Regex("[^A-Za-z0-9_-]"), "_")
                        val prefix = if (lang == AppLanguage.EN) "Invoice" else "Ankara"
                        val filename = "${prefix}_${safeNumber}_PAID.pdf"
                        val pdfBytes = InvoicePdfGenerator.generatePdfBytes(updatedItem, currentSettings, lang)
                        if (pdfBytes.isNotEmpty()) {
                            repository.savePdfToPublicDocuments(filename, pdfBytes)
                        }
                    }
                }
                refreshSavedPublicPdfs()
            }
            refreshStorageStatus()
            val split = updatedItem.labourSplit
            val beforeSplit = before.labourSplit
            val labourDelta = FinancialMathEngine.subtractNonNegative(
                split.recognizedIncomeAmountPaid,
                beforeSplit.recognizedIncomeAmountPaid
            )
            val channelLabel = FormatUtils.localizedMethod(normalizedChannel, lang)
            val msg = when {
                !split.hasLabourItems -> tr(
                    lang,
                    "Malipo ya vifaa vya mteja yamerekodiwa (0 $cur imeingia Wallet — hakuna Labour Charge).",
                    "Client-materials payment recorded (0 $cur credited to Wallet — no Labour Charge)."
                )
                split.hasBothMaterialAndLabour -> tr(
                    lang,
                    "Malipo yamerekodiwa! Labour Charge (${FormatUtils.formatCompactMoney(labourDelta, cur)}) imeingia Wallet ($channelLabel); vifaa vya mteja vimetengwa.",
                    "Partial payment recorded! Labour Charge (${FormatUtils.formatCompactMoney(labourDelta, cur)}) entered Wallet ($channelLabel); client materials excluded."
                )
                else -> tr(
                    lang,
                    "Malipo ya awamu! Labour Charge (${FormatUtils.formatCompactMoney(labourDelta, cur)}) imeingia Wallet ($channelLabel).",
                    "Partial payment recorded! Labour Charge (${FormatUtils.formatCompactMoney(labourDelta, cur)}) entered Wallet ($channelLabel)."
                )
            }
            emitNotice(
                message = msg,
                undoLabel = tr(lang, "Tendua", "Undo"),
                onUndo = {
                    launchSafe {
                        repository.saveInvoice(before.invoice, before.orderedItems)
                        emitNotice(tr(language.value, "Imetenduliwa.", "Restored."))
                    }
                }
            )
        }
    }

    fun duplicateInvoice(invoiceId: String) {
        launchSafe {
            val copy = repository.duplicateInvoice(invoiceId) ?: return@launchSafe
            emitNotice(
                tr(
                    language.value,
                    "Nakala mpya ya ankara (${copy.number}) imeundwa.",
                    "Duplicated invoice as ${copy.number}."
                )
            )
        }
    }

    fun buildInvoiceShareText(item: InvoiceWithItems): String {
        val s = settings.value
        val cur = s.currency.ifBlank { "TZS" }
        val biz = s.businessName.ifBlank { "Mengidata" }
        val lang = language.value
        val split = item.labourSplit
        return buildString {
            appendLine("*$biz — ${tr(lang, "ANKARA", "INVOICE")} ${item.invoice.number}*")
            appendLine("${tr(lang, "Mteja", "Customer")}: ${item.invoice.customerName}")
            val dateWithTime = FormatUtils.formatDateWithTime(item.invoice.issueDate, item.invoice.createdAt, lang)
            val dateLine = if (item.invoice.dueDate.isNotBlank()) {
                "${tr(lang, "Tarehe", "Date")}: $dateWithTime | ${tr(lang, "Mwisho", "Due")}: ${item.invoice.dueDate}"
            } else {
                "${tr(lang, "Tarehe", "Date")}: $dateWithTime"
            }
            appendLine(dateLine)
            appendLine()
            if (split.hasBothMaterialAndLabour) {
                appendLine("*1. ${tr(lang, "VIFAA VYA MTEJA / MATERIALS", "CLIENT MATERIALS")}*")
                split.materialItems.forEach { line ->
                    appendLine("• ${line.description} (${line.formattedQtyWithUnit} × ${FormatUtils.formatMoney(line.price, cur)}) = ${FormatUtils.formatMoney(line.lineTotal, cur)}")
                }
                appendLine("_${tr(lang, "Jumla ya Vifaa vya Mteja", "Client Materials Subtotal")}: ${FormatUtils.formatMoney(split.materialSubtotal, cur)}_")
                appendLine()
                appendLine("*2. ${tr(lang, "LABOUR CHARGE / UFUNDI", "LABOUR CHARGE")}*")
                split.labourItems.forEach { line ->
                    appendLine("• ${line.description} (${line.formattedQtyWithUnit} × ${FormatUtils.formatMoney(line.price, cur)}) = ${FormatUtils.formatMoney(line.lineTotal, cur)}")
                }
                appendLine("_${tr(lang, "Jumla ya Labour Charge", "Labour Charge Subtotal")}: ${FormatUtils.formatMoney(split.labourSubtotal, cur)}_")
            } else {
                if (split.hasLabourItems) {
                    appendLine("*${tr(lang, "LABOUR CHARGE / UFUNDI", "LABOUR CHARGE")}*")
                } else if (split.hasMaterialItems) {
                    appendLine("*${tr(lang, "VIFAA VYA MTEJA / MATERIALS", "CLIENT MATERIALS")}*")
                }
                item.orderedItems.forEach { line ->
                    appendLine("• ${line.description} (${line.formattedQtyWithUnit} × ${FormatUtils.formatMoney(line.price, cur)}) = ${FormatUtils.formatMoney(line.lineTotal, cur)}")
                }
            }
            appendLine()
            appendLine("*${tr(lang, "Jumla Kuu", "Grand Total")}: ${FormatUtils.formatMoney(item.total, cur)}*")
            if (item.invoice.amountPaid > 0.005) {
                appendLine("${tr(lang, "Imelipwa", "Paid")}: ${FormatUtils.formatMoney(item.invoice.amountPaid, cur)}")
            }
            appendLine("*${tr(lang, "Salio", "Balance Due")}: ${FormatUtils.formatMoney(item.balance, cur)}*")
            if (s.paymentDetails.isNotBlank()) {
                appendLine()
                appendLine(tr(lang, "Maelezo ya Malipo:", "Payment Details:"))
                appendLine(s.paymentDetails)
            }
        }.trim()
    }

    fun deleteInvoice(invoiceId: String) {
        launchSafe {
            repository.deleteInvoice(invoiceId)
            refreshStorageStatus()
            emitNotice(
                tr(
                    language.value,
                    "Ankara imehamishwa kwenye Kikapu cha Urejeshaji (unaweza kuirejesha).",
                    "Invoice moved to Recovery Vault (can be restored anytime)."
                )
            )
        }
    }

    fun exportInvoicePdf(invoiceWithItems: InvoiceWithItems) {
        launchSafe {
            val lang = language.value
            val currentSettings = settings.value
            val safeNumber = invoiceWithItems.invoice.number.ifBlank { "INV" }.replace(Regex("[^A-Za-z0-9_-]"), "_")
            val prefix = if (lang == AppLanguage.EN) "Invoice" else "Ankara"
            val filename = "${prefix}_$safeNumber.pdf"
            val savedResult = withContext(Dispatchers.IO) {
                runCatching {
                    val generated = InvoicePdfGenerator.generatePdfBytes(invoiceWithItems, currentSettings, lang)
                    require(generated.isNotEmpty()) { "Generated Invoice PDF is empty." }
                    val uri = repository.savePdfToPublicDocuments(filename, generated)
                    generated to uri
                }
            }
            refreshSavedPublicPdfs()
            savedResult.onSuccess { (_, uri) ->
                val msg = if (uri != null) {
                    tr(
                        lang,
                        "✓ PDF ya Ankara ($filename) imehifadhiwa kwenye Simu (Documents/Mengidata/Ankara & Download/Mengidata)!",
                        "✓ Invoice PDF ($filename) saved to Phone (Documents/Mengidata/Ankara & Download/Mengidata)!"
                    )
                } else {
                    tr(
                        lang,
                        "✓ PDF ya Ankara ($filename) imehifadhiwa kwenye mfumo!",
                        "✓ Invoice PDF ($filename) saved!"
                    )
                }
                showToastSafe(msg)
                emitNotice(msg)
            }.onFailure { err ->
                val errMsg = tr(
                    lang,
                    "Imeshindwa kuhifadhi PDF ya Ankara: ${err.localizedMessage ?: "hitilafu"}",
                    "Failed to save Invoice PDF: ${err.localizedMessage ?: "error"}"
                )
                showToastSafe(errMsg)
                emitNotice(errMsg)
            }
        }
    }

    fun printInvoicePdf(context: android.content.Context, invoiceWithItems: InvoiceWithItems) {
        launchSafe {
            val lang = language.value
            val currentSettings = settings.value
            val bytes = withContext(Dispatchers.IO) {
                runCatching {
                    InvoicePdfGenerator.generatePdfBytes(invoiceWithItems, currentSettings, lang)
                }.getOrNull()
            }
            if (bytes == null || bytes.isEmpty()) {
                emitNotice(tr(lang, "Imeshindwa kuandaa Ankara ya kuchapisha.", "Failed to prepare Invoice PDF for printing."))
                return@launchSafe
            }
            val titlePrefix = if (lang == AppLanguage.EN) "Invoice" else "Ankara"
            val ok = runCatching {
                InvoicePdfGenerator.printInvoicePdf(
                    context = context,
                    title = "$titlePrefix ${invoiceWithItems.invoice.number}",
                    pdfBytes = bytes
                )
            }.getOrDefault(false)
            if (!ok) {
                emitNotice(tr(lang, "Chapishaji haupatikani kwenye kifaa hiki.", "Print service is unavailable on this device."))
            }
        }
    }

    // --- Bills ---

    fun saveBill(bill: BillEntity, explicitFeeOverride: Double? = null) {
        launchSafe {
            val originalRawName = bill.name.trim()
            val saved = repository.saveBill(bill, explicitFeeOverride = explicitFeeOverride)
            refreshStorageStatus()
            val cur = settings.value.currency.ifBlank { "TZS" }
            if (saved.amount >= prefs.largeBillThreshold.value) {
                triggerLargeBillWarning(
                    billName = saved.name,
                    amount = saved.amount,
                    category = saved.category
                )
            } else {
                notificationManager.notifyBillEvent(
                    bill = saved,
                    currency = cur,
                    language = language.value,
                    justPaid = saved.paid
                )
            }
            val appliedExplicitFee = if (saved.paid) {
                explicitFeeOverride?.let { SystemStabilityEngine.safeMoney(it) } ?: 0.0
            } else {
                0.0
            }
            val feePart = if (appliedExplicitFee > 0.005) {
                " · +${tr(language.value, "Makato", "Fee")}: ${FormatUtils.formatMoney(appliedExplicitFee, cur)}"
            } else {
                ""
            }
            val renamed = originalRawName.isNotBlank() && !saved.name.equals(originalRawName, ignoreCase = true)
            val msg = if (renamed) {
                tr(
                    language.value,
                    "Bili imehifadhiwa kiotomatiki kama \"${saved.name}\"$feePart.",
                    "Bill auto-saved as unique name \"${saved.name}\"$feePart."
                )
            } else {
                tr(language.value, "Bili imehifadhiwa$feePart.", "Bill saved$feePart.")
            }
            emitNotice(msg)
        }
    }

    fun toggleBillPaid(billId: String) {
        launchSafe {
            val before = repository.toggleBillPaid(billId) ?: return@launchSafe
            refreshStorageStatus()
            if (!before.paid) {
                if (before.amount >= prefs.largeBillThreshold.value) {
                    triggerLargeBillWarning(
                        billName = before.name,
                        amount = before.amount,
                        category = before.category
                    )
                } else {
                    notificationManager.notifyBillEvent(
                        bill = before.copy(paid = true),
                        currency = settings.value.currency.ifBlank { "TZS" },
                        language = language.value,
                        justPaid = true
                    )
                }
            }
            emitNotice(
                message = if (before.paid) {
                    tr(language.value, "Malipo ya bili yametenduliwa.", "Bill marked unpaid.")
                } else {
                    tr(language.value, "Bili imelipwa na kurekodiwa kwenye matumizi.", "Bill marked paid and logged as expense.")
                },
                undoLabel = tr(language.value, "Tendua", "Undo"),
                onUndo = {
                    launchSafe {
                        repository.saveBill(before)
                        emitNotice(tr(language.value, "Imetenduliwa.", "Restored."))
                    }
                }
            )
        }
    }

    fun scheduleNextRecurringBill(billId: String) {
        launchSafe {
            val next = repository.scheduleNextRecurringBill(billId) ?: return@launchSafe
            emitNotice(
                tr(
                    language.value,
                    "Bili ya mwezi ujao (${next.dueDate}) imepangwa!",
                    "Next month's recurring bill (${next.dueDate}) scheduled!"
                )
            )
        }
    }

    fun deleteBill(billId: String) {
        launchSafe {
            repository.deleteBill(billId)
            refreshStorageStatus()
            emitNotice(
                tr(
                    language.value,
                    "Bili imehamishwa kwenye Kikapu cha Urejeshaji.",
                    "Bill moved to Recovery Vault."
                )
            )
        }
    }

    fun duplicateBill(bill: BillEntity) {
        launchSafe {
            val nextDate = FormatUtils.addMonthsIso(bill.dueDate.ifBlank { FormatUtils.todayIso() }, 1)
            repository.saveBill(
                bill.copy(
                    id = "",
                    paid = false,
                    paidDate = "",
                    linkedTxnId = "",
                    dueDate = nextDate
                )
            )
            refreshStorageStatus()
            emitNotice(
                tr(
                    language.value,
                    "Nakala ya bili (${bill.name}) imeongezwa kwa $nextDate.",
                    "Bill duplicated (${bill.name}) for $nextDate."
                )
            )
        }
    }

    fun payAllDueBills() {
        launchSafe {
            val today = FormatUtils.todayIso()
            val activeMonth = _selectedBillMonthKey.value.ifBlank { FormatUtils.currentMonthKey() }
            val targets = bills.value.filter { bill ->
                !bill.paid &&
                    (bill.isOverdue || bill.dueDate <= today) &&
                    BillsComparisonEngine.resolveBillMonthKey(bill, today) == activeMonth
            }
            if (targets.isEmpty()) {
                val monthLabel = FormatUtils.monthYearLabel(activeMonth, language.value)
                emitNotice(
                    tr(
                        language.value,
                        "Hakuna bili za $monthLabel zilizochelewa au zinazodaiwa.",
                        "No unpaid due bills for $monthLabel."
                    )
                )
                return@launchSafe
            }
            val paidCount = repository.payBillsBatch(targets.map { it.id })
            refreshStorageStatus()
            val monthLabel = FormatUtils.monthYearLabel(activeMonth, language.value)
            emitNotice(
                tr(
                    language.value,
                    "Bili $paidCount za $monthLabel zimelipwa na kukatwa kwenye mfumo.",
                    "$paidCount due bills for $monthLabel marked paid and deducted."
                )
            )
        }
    }

    fun duplicateTransaction(txn: TransactionEntity) {
        launchSafe {
            repository.saveTransaction(
                txn.copy(
                    id = "",
                    date = FormatUtils.todayIso(),
                    linkedId = "",
                    source = if (txn.source == "bill" || txn.source == "invoice") "manual" else txn.source
                )
            )
            refreshStorageStatus()
            emitNotice(
                tr(
                    language.value,
                    "Nakala ya muamala imehifadhiwa kwa leo.",
                    "Transaction duplicated for today."
                )
            )
        }
    }

    fun depositToWallet(
        amount: Double,
        channel: String,
        description: String,
        party: String = "",
        date: String = FormatUtils.todayIso()
    ) {
        launchSafe {
            val saved = repository.depositToWallet(amount, channel, description, party, date)
            if (saved != null) {
                refreshStorageStatus()
                val cur = settings.value.currency.ifBlank { "TZS" }
                emitNotice(
                    tr(
                        language.value,
                        "Imeingia kwenye Wallet (${saved.method}): ${FormatUtils.formatMoney(saved.amount, cur)}",
                        "Added to Wallet (${saved.method}): ${FormatUtils.formatMoney(saved.amount, cur)}"
                    )
                )
            }
        }
    }

    fun withdrawOutOfWallet(
        amount: Double,
        channel: String,
        description: String,
        party: String = "",
        category: String = "Matumizi mengine",
        date: String = FormatUtils.todayIso(),
        feeAmount: Double? = null,
        coverFromSystemWallet: Boolean = true
    ) {
        launchSafe {
            val result = repository.withdrawOutOfWallet(
                amount = amount,
                channel = channel,
                description = description,
                party = party,
                category = category,
                date = date,
                feeAmount = feeAmount,
                coverFromSystemWallet = coverFromSystemWallet
            )
            if (result != null) {
                refreshStorageStatus()
                val cur = settings.value.currency.ifBlank { "TZS" }
                val feePart = if (result.appliedFee > 0.005) {
                    " · ${tr(language.value, "Makato", "Fee")}: ${FormatUtils.formatMoney(result.appliedFee, cur)}"
                } else ""
                val coverPart = if (result.coveredFromSystemAmount > 0.005) {
                    " · ${tr(language.value, "Wallet ya Mfumo imejaliza", "System Wallet covered")} ${FormatUtils.formatMoney(result.coveredFromSystemAmount, cur)}"
                } else ""
                emitNotice(
                    tr(
                        language.value,
                        "Imetolewa kwenye Wallet (${result.expenseTxn.method}): ${FormatUtils.formatMoney(result.expenseTxn.amount, cur)}$feePart$coverPart",
                        "Withdrawn from Wallet (${result.expenseTxn.method}): ${FormatUtils.formatMoney(result.expenseTxn.amount, cur)}$feePart$coverPart"
                    )
                )
            }
        }
    }

    fun withdrawFromWallet(
        amount: Double,
        channel: String,
        description: String,
        party: String = "",
        category: String = "Kutoa Pesa Taslimu",
        date: String = FormatUtils.todayIso(),
        feeAmount: Double? = null
    ) {
        launchSafe {
            val result = repository.withdrawFromWallet(amount, channel, description, party, category, date, feeAmount)
            if (result != null) {
                val (saved, appliedFee) = result
                refreshStorageStatus()
                val cur = settings.value.currency.ifBlank { "TZS" }
                val feePart = if (appliedFee > 0.005) " · ${tr(language.value, "Makato", "Fee")}: ${FormatUtils.formatMoney(appliedFee, cur)}" else ""
                emitNotice(
                    tr(
                        language.value,
                        "Umetoa pesa Cash (Taslimu) ${FormatUtils.formatMoney(saved.amount, cur)} kutoka ${saved.method}$feePart",
                        "Cashed out ${FormatUtils.formatMoney(saved.amount, cur)} from ${saved.method} to Cash (Taslimu)$feePart"
                    )
                )
            }
        }
    }

    fun transferBetweenWallets(
        fromChannel: String,
        toChannel: String,
        amount: Double,
        note: String = "",
        date: String = FormatUtils.todayIso(),
        feeAmount: Double? = null
    ) {
        launchSafe {
            val (ok, appliedFee) = repository.transferBetweenWallets(fromChannel, toChannel, amount, note, date, feeAmount)
            if (ok) {
                refreshStorageStatus()
                val cur = settings.value.currency.ifBlank { "TZS" }
                val feePart = if (appliedFee > 0.005) " · ${tr(language.value, "Makato Auto", "Auto Fee")}: ${FormatUtils.formatMoney(appliedFee, cur)}" else ""
                emitNotice(
                    tr(
                        language.value,
                        "Uhamisho umekamilika: ${FormatUtils.formatMoney(amount, cur)} ($fromChannel → $toChannel)$feePart",
                        "Transfer complete: ${FormatUtils.formatMoney(amount, cur)} ($fromChannel → $toChannel)$feePart"
                    )
                )
            }
        }
    }

    fun withdrawFromWalletToDepends(
        amount: Double,
        fromChannel: String,
        note: String = "",
        date: String = FormatUtils.todayIso(),
        feeAmount: Double? = null
    ) {
        launchSafe {
            val (ok, appliedFee) = repository.withdrawFromWalletToDepends(amount, fromChannel, note, date, feeAmount)
            if (ok) {
                refreshStorageStatus()
                val cur = settings.value.currency.ifBlank { "TZS" }
                val feePart = if (appliedFee > 0.005) " · ${tr(language.value, "Makato Auto", "Auto Fee")}: ${FormatUtils.formatMoney(appliedFee, cur)}" else ""
                emitNotice(
                    tr(
                        language.value,
                        "Imetoka Wallet ($fromChannel) kwenda Depends: ${FormatUtils.formatMoney(amount, cur)}$feePart",
                        "Moved from Wallet ($fromChannel) to Depends: ${FormatUtils.formatMoney(amount, cur)}$feePart"
                    )
                )
            }
        }
    }

    fun spendFromDepends(
        amount: Double,
        description: String,
        category: String = "Matumizi mengine",
        party: String = "",
        date: String = FormatUtils.todayIso()
    ) {
        launchSafe {
            val saved = repository.spendFromDepends(amount, description, category, party, date)
            if (saved != null) {
                refreshStorageStatus()
                val cur = settings.value.currency.ifBlank { "TZS" }
                emitNotice(
                    tr(
                        language.value,
                        "Matumizi binafsi yamekatwa kwenye Depends: ${FormatUtils.formatMoney(saved.amount, cur)}",
                        "Personal expense deducted from Depends: ${FormatUtils.formatMoney(saved.amount, cur)}"
                    )
                )
            }
        }
    }

    fun returnDependsToWallet(
        amount: Double,
        toChannel: String,
        note: String = "",
        date: String = FormatUtils.todayIso()
    ) {
        launchSafe {
            val ok = repository.returnDependsToWallet(amount, toChannel, note, date)
            if (ok) {
                refreshStorageStatus()
                val cur = settings.value.currency.ifBlank { "TZS" }
                emitNotice(
                    tr(
                        language.value,
                        "Imerudishwa kutoka Depends kwenda $toChannel: ${FormatUtils.formatMoney(amount, cur)}",
                        "Returned from Depends to $toChannel: ${FormatUtils.formatMoney(amount, cur)}"
                    )
                )
            }
        }
    }

    fun withdrawFromWalletForHouseholdBill(
        amount: Double,
        channel: String,
        description: String,
        payee: String = "",
        existingBillId: String? = null,
        date: String = FormatUtils.todayIso(),
        feeAmount: Double? = null
    ) {
        launchSafe {
            val result = repository.withdrawFromWalletForHouseholdBill(
                amount = amount,
                channel = channel,
                description = description,
                payee = payee,
                existingBillId = existingBillId,
                date = date,
                feeAmount = feeAmount
            )
            if (result != null) {
                val (saved, appliedFee) = result
                refreshStorageStatus()
                val cur = settings.value.currency.ifBlank { "TZS" }
                val feePart = if (appliedFee > 0.005) " + ${tr(language.value, "Makato Auto", "Auto Fee")} ${FormatUtils.formatMoney(appliedFee, cur)}" else ""
                emitNotice(
                    tr(
                        language.value,
                        "Bili ya Nyumbani imelipwa kutoka Wallet (${saved.method}): ${FormatUtils.formatMoney(saved.amount, cur)}$feePart",
                        "Household Bill paid from Wallet (${saved.method}): ${FormatUtils.formatMoney(saved.amount, cur)}$feePart"
                    )
                )
            }
        }
    }

    fun reconcileWalletChannelBalance(
        channel: String,
        actualBalance: Double,
        note: String = "",
        date: String = FormatUtils.todayIso()
    ) {
        launchSafe {
            val res = repository.reconcileWalletChannelBalance(channel, actualBalance, note, date)
            refreshStorageStatus()
            val cur = settings.value.currency.ifBlank { "TZS" }
            val channelLabel = FormatUtils.localizedMethod(res.channel, language.value)
            val msg = if (res.adjustmentTxn == null) {
                tr(
                    language.value,
                    "Salio la $channelLabel tayari ni sahihi (${FormatUtils.formatMoney(res.actualBalance, cur)}).",
                    "$channelLabel balance is already exact (${FormatUtils.formatMoney(res.actualBalance, cur)})."
                )
            } else {
                tr(
                    language.value,
                    "Salio halisi la $channelLabel limewekwa kuwa ${FormatUtils.formatMoney(res.actualBalance, cur)}. Historia ya pesa zilizopita imebaki salama.",
                    "Actual balance for $channelLabel set to ${FormatUtils.formatMoney(res.actualBalance, cur)}. Pass-through history preserved."
                )
            }
            emitNotice(msg)
        }
    }

    fun refreshNotificationListenerStatus() {
        val app = getApplication<Application>()
        AccountBalanceVault.ensureInitialized(app)
        _notificationListenerEnabled.value = BankMobileMoneyNotificationService.isListenerEnabled(app)
    }

    fun openNotificationListenerSettings(): Intent =
        BankMobileMoneyNotificationService.buildSettingsIntent()

    fun onIncomingSharedAlertText(text: String?) {
        val clean = text?.trim().orEmpty()
        if (clean.isNotEmpty()) {
            _pendingSharedAlertText.value = clean
        }
    }

    fun clearPendingSharedAlertText() {
        _pendingSharedAlertText.value = null
    }

    fun setAutoSyncDetectedBalances(@Suppress("UNUSED_PARAMETER") enabled: Boolean) {
        val app = getApplication<Application>()
        AccountBalanceVault.setAutoSyncToWallet(app, false)
        emitNotice(
            tr(
                language.value,
                "Ulinzi umewashwa: App haitaongeza kiasi chochote auto bila notification na ruhusa yako.",
                "Protection active: App never auto-adds amounts without sending you a notification for approval."
            )
        )
    }

    fun approveIncomingDetectedAlert(alertId: String, syncToWallet: Boolean = true) {
        launchSafe {
            val app = getApplication<Application>()
            val approved = AccountBalanceVault.approvePendingAlert(app, alertId) ?: return@launchSafe
            val cur = settings.value.currency.ifBlank { "TZS" }
            if (syncToWallet) {
                val ch = FormatUtils.normalizePaymentMethod(approved.walletChannel)
                val matching = AccountBalanceVault.accounts.value.filter {
                    FormatUtils.samePaymentMethod(it.walletChannel, ch) && it.hasExplicitBalance
                }
                val chTotal = if (matching.isNotEmpty()) {
                    FinancialMathEngine.sumMoneyOf(matching) { it.balance }
                } else {
                    approved.balance
                }
                repository.applyDetectedSmsAlertToWallet(
                    channel = ch,
                    displayName = approved.displayName,
                    balance = approved.balance,
                    hasExplicitBalance = approved.hasExplicitBalance,
                    inflowAmount = approved.lastInflowAmount,
                    outflowAmount = approved.lastOutflowAmount,
                    feeAmount = approved.lastFeeAmount,
                    counterparty = approved.lastCounterparty,
                    reference = approved.lastReference,
                    snippet = approved.lastAlertSnippet,
                    date = FormatUtils.todayIso(),
                    reconcileExactBalance = approved.hasExplicitBalance,
                    targetChannelTotalBalance = chTotal
                )
                refreshStorageStatus()
            }
            val detailParts = buildList {
                if (approved.lastInflowAmount > 0.005) {
                    add("${tr(language.value, "Imeingia", "In")}: +${FormatUtils.formatCompactMoney(approved.lastInflowAmount, cur)}")
                }
                if (approved.lastOutflowAmount > 0.005) {
                    add("${tr(language.value, "Imetumiwa", "Spent")}: -${FormatUtils.formatCompactMoney(approved.lastOutflowAmount, cur)}")
                }
                if (approved.lastFeeAmount > 0.005) {
                    add("${tr(language.value, "Makato", "Fee")}: -${FormatUtils.formatCompactMoney(approved.lastFeeAmount, cur)}")
                }
                if (approved.hasExplicitBalance) {
                    add("${tr(language.value, "Salio", "Bal")}: ${FormatUtils.formatMoney(approved.balance, cur)}")
                }
            }.joinToString(" · ")
            emitNotice(
                tr(
                    language.value,
                    "Imethibitishwa (${approved.displayName}): $detailParts",
                    "Approved (${approved.displayName}): $detailParts"
                )
            )
        }
    }

    fun dismissIncomingDetectedAlert(alertId: String) {
        val app = getApplication<Application>()
        if (AccountBalanceVault.dismissPendingAlert(app, alertId)) {
            emitNotice(
                tr(
                    language.value,
                    "Taarifa mpya imepuuzwa — hakuna kiasi kilichoongezwa kwenye mfumo.",
                    "Incoming alert dismissed — no amount added to your system."
                )
            )
        }
    }

    fun scanAndSaveAccountAlerts(rawText: String, alsoSyncWallet: Boolean = true) {
        launchSafe {
            val app = getApplication<Application>()
            val allParsedTxns = AccountAlertParser.parseTransactionBatch(rawText)
            val latestByAccount = AccountAlertParser.parseBatch(rawText)
            if (allParsedTxns.isEmpty() || latestByAccount.isEmpty()) {
                emitNotice(
                    tr(
                        language.value,
                        "Hakuna muamala au salio la Benki/Mtandao wa Simu lililotambuliwa. Bandika SMS kamili ya muamala au yenye neno 'Salio'.",
                        "No Bank or Mobile Money alert found. Paste the full transaction or balance SMS."
                    )
                )
                return@launchSafe
            }
            val savedRecords = latestByAccount.map { parsed ->
                AccountBalanceVault.upsertFromAlert(
                    context = app,
                    parsed = parsed,
                    sourceLabel = "sms_scan"
                )
            }
            if (alsoSyncWallet) {
                val today = FormatUtils.todayIso()
                // 1. Record every individual SMS inflow, outflow & fee cleanly without calibrating intermediate balances
                allParsedTxns.forEach { parsed ->
                    repository.applyDetectedSmsAlertToWallet(
                        channel = parsed.provider.walletChannel,
                        displayName = parsed.provider.displayName,
                        balance = parsed.balance,
                        hasExplicitBalance = parsed.hasExplicitBalance,
                        inflowAmount = parsed.inflowAmount,
                        outflowAmount = parsed.outflowAmount,
                        feeAmount = parsed.feeAmount,
                        counterparty = parsed.counterparty,
                        reference = parsed.reference,
                        snippet = parsed.rawSnippet,
                        date = today,
                        reconcileExactBalance = false
                    )
                }
                // 2. Calibrate each touched channel ONCE to its latest explicit detected balance total
                val touchedChannels = savedRecords
                    .filter { it.hasExplicitBalance }
                    .map { FormatUtils.normalizePaymentMethod(it.walletChannel) }
                    .distinct()
                val allCurrent = AccountBalanceVault.accounts.value
                touchedChannels.forEach { ch ->
                    val matchingWithBalance = allCurrent.filter {
                        FormatUtils.samePaymentMethod(it.walletChannel, ch) && it.hasExplicitBalance
                    }
                    if (matchingWithBalance.isNotEmpty()) {
                        val chTotal = FinancialMathEngine.sumMoneyOf(matchingWithBalance) { it.balance }
                        repository.reconcileWalletChannelBalance(
                            channel = ch,
                            actualBalance = chTotal,
                            note = "Utambuzi wa SMS ($ch)",
                            date = today
                        )
                    }
                }
                refreshStorageStatus()
            }
            val cur = settings.value.currency.ifBlank { "TZS" }
            val namesSummary = savedRecords.joinToString(", ") { rec ->
                if (rec.hasExplicitBalance) {
                    "${rec.displayName} (${FormatUtils.formatCompactMoney(rec.balance, cur)})"
                } else {
                    rec.displayName
                }
            }
            emitNotice(
                if (alsoSyncWallet) {
                    tr(
                        language.value,
                        "SMS (${allParsedTxns.size}) zimesomwa & kusawazishwa: $namesSummary",
                        "Scanned (${allParsedTxns.size}) SMS & synced to Wallet: $namesSummary"
                    )
                } else {
                    tr(
                        language.value,
                        "SMS (${allParsedTxns.size}) zimetambuliwa: $namesSummary",
                        "Detected (${allParsedTxns.size}) SMS alerts: $namesSummary"
                    )
                }
            )
        }
    }

    fun saveManualDetectedAccount(
        providerKey: String,
        displayName: String,
        kind: DetectedAccountKind,
        walletChannel: String,
        balance: Double,
        accountHint: String = "",
        alsoSyncWallet: Boolean = true
    ) {
        launchSafe {
            val app = getApplication<Application>()
            val cur = settings.value.currency.ifBlank { "TZS" }
            val saved = AccountBalanceVault.upsertManual(
                context = app,
                providerKey = providerKey,
                displayName = displayName,
                kind = kind,
                walletChannel = walletChannel,
                balance = balance,
                currency = cur,
                accountHint = accountHint
            )
            if (alsoSyncWallet) {
                val ch = FormatUtils.normalizePaymentMethod(saved.walletChannel)
                val chTotal = FinancialMathEngine.sumMoneyOf(
                    AccountBalanceVault.accounts.value.filter { FormatUtils.samePaymentMethod(it.walletChannel, ch) }
                ) { it.balance }
                repository.reconcileWalletChannelBalance(
                    channel = ch,
                    actualBalance = chTotal,
                    note = "Akaunti: ${saved.displayName}",
                    date = FormatUtils.todayIso()
                )
                refreshStorageStatus()
            }
            emitNotice(
                tr(
                    language.value,
                    "${saved.displayName} imehifadhiwa: ${FormatUtils.formatMoney(saved.balance, cur)}",
                    "${saved.displayName} saved: ${FormatUtils.formatMoney(saved.balance, cur)}"
                )
            )
        }
    }

    fun syncDetectedChannelToWallet(walletChannel: String) {
        launchSafe {
            val ch = FormatUtils.normalizePaymentMethod(walletChannel)
            val matching = AccountBalanceVault.accounts.value.filter {
                FormatUtils.samePaymentMethod(it.walletChannel, ch)
            }
            if (matching.isEmpty()) return@launchSafe
            val chTotal = FinancialMathEngine.sumMoneyOf(matching) { it.balance }
            val labelNames = matching.joinToString(" + ") { it.displayName }
            val res = repository.reconcileWalletChannelBalance(
                channel = ch,
                actualBalance = chTotal,
                note = "Sawazisha: $labelNames",
                date = FormatUtils.todayIso()
            )
            refreshStorageStatus()
            val cur = settings.value.currency.ifBlank { "TZS" }
            val chLabel = FormatUtils.localizedMethod(res.channel, language.value)
            emitNotice(
                tr(
                    language.value,
                    "$chLabel imesawazishwa na salio halisi (${FormatUtils.formatMoney(res.actualBalance, cur)}).",
                    "$chLabel synced to detected balance (${FormatUtils.formatMoney(res.actualBalance, cur)})."
                )
            )
        }
    }

    fun syncAllDetectedAccountsToWallet() {
        launchSafe {
            val all = AccountBalanceVault.accounts.value
            if (all.isEmpty()) return@launchSafe
            val byChannel = all.groupBy { FormatUtils.normalizePaymentMethod(it.walletChannel) }
            byChannel.forEach { (ch, items) ->
                val chTotal = FinancialMathEngine.sumMoneyOf(items) { it.balance }
                val names = items.joinToString(" + ") { it.displayName }
                repository.reconcileWalletChannelBalance(
                    channel = ch,
                    actualBalance = chTotal,
                    note = "Sawazisha: $names",
                    date = FormatUtils.todayIso()
                )
            }
            refreshStorageStatus()
            val cur = settings.value.currency.ifBlank { "TZS" }
            val total = FinancialMathEngine.sumMoneyOf(all) { it.balance }
            emitNotice(
                tr(
                    language.value,
                    "Akaunti zote (${all.size}) zimesawazishwa na Wallet: ${FormatUtils.formatMoney(total, cur)}",
                    "All ${all.size} accounts synced to Wallet: ${FormatUtils.formatMoney(total, cur)}"
                )
            )
        }
    }

    fun deleteDetectedAccount(accountId: String) {
        val app = getApplication<Application>()
        AccountBalanceVault.deleteAccount(app, accountId)
        emitNotice(
            tr(
                language.value,
                "Akaunti imeondolewa kwenye orodha ya utambuzi.",
                "Account removed from detected balances."
            )
        )
    }

    fun recordNetworkFee(
        amount: Double,
        channel: String,
        description: String = "",
        date: String = FormatUtils.todayIso()
    ) {
        launchSafe {
            val saved = repository.recordNetworkFee(amount, channel, description, date)
            if (saved != null) {
                refreshStorageStatus()
                val cur = settings.value.currency.ifBlank { "TZS" }
                emitNotice(
                    tr(
                        language.value,
                        "Makato ya ${saved.method} yamerekodiwa: ${FormatUtils.formatMoney(saved.amount, cur)}",
                        "${saved.method} fee recorded: ${FormatUtils.formatMoney(saved.amount, cur)}"
                    )
                )
            }
        }
    }

    fun buildShareTransactionReceiptIntent(txn: TransactionEntity): Intent {
        val s = settings.value
        val lang = language.value
        val currency = s.currency.ifBlank { "TZS" }
        val bucket = AutoAccountingEngine.classifyTransaction(txn)
        val business = s.businessName.ifBlank { "Mengidata" }
        val text = buildString {
            appendLine("$business — ${tr(lang, "RISITI YA MUAMALA", "TRANSACTION RECEIPT")}")
            appendLine("────────────────────────")
            appendLine("${tr(lang, "Aina", "Category")}: ${bucket.label(lang)}")
            appendLine("${tr(lang, "Maelezo", "Description")}: ${txn.description}")
            if (txn.party.isNotBlank()) {
                appendLine("${tr(lang, "Mhusika", "Contact")}: ${txn.party}")
            }
            appendLine("${tr(lang, "Kiasi", "Amount")}: ${FormatUtils.formatMoney(txn.amount, currency)}")
            appendLine("${tr(lang, "Njia ya Malipo", "Payment Method")}: ${FormatUtils.localizedMethod(txn.method, lang)}")
            appendLine("${tr(lang, "Tarehe", "Date")}: ${txn.date}")
            if (txn.reference.isNotBlank()) {
                appendLine("${tr(lang, "Kumbukumbu", "Reference")}: ${txn.reference}")
            }
            if (txn.notes.isNotBlank()) {
                appendLine("${tr(lang, "Maelezo ya ziada", "Notes")}: ${txn.notes}")
            }
        }
        return Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "$business · ${txn.description}")
            putExtra(Intent.EXTRA_TEXT, text)
        }
    }

    fun buildShareInvoicePdfIntent(invoiceWithItems: InvoiceWithItems): Intent? {
        val app = getApplication<Application>()
        val lang = language.value
        val pdfBytes = InvoicePdfGenerator.generatePdfBytes(invoiceWithItems, settings.value, lang)
        val filePrefix = tr(lang, "Ankara", "Invoice")
        val filename = "${filePrefix}_${invoiceWithItems.invoice.number.replace(" ", "_")}.pdf"
        return buildSharePdfFileIntent(
            app = app,
            filename = filename,
            pdfBytes = pdfBytes,
            subject = "${settings.value.businessName.ifBlank { "Mengidata" }} · $filePrefix ${invoiceWithItems.invoice.number}",
            bodyText = tr(
                lang,
                "Tafadhali pokea ankara ya PDF namba ${invoiceWithItems.invoice.number} kwa ${invoiceWithItems.invoice.customerName}.",
                "Please find attached invoice PDF ${invoiceWithItems.invoice.number} for ${invoiceWithItems.invoice.customerName}."
            )
        )
    }

    fun openStatementPdfPreview(
        period: PeriodFilter = selectedPeriod.value,
        requestedFormat: PdfPageFormat = PdfPageFormat.AUTO_DEVICE,
        screenWidthDp: Int = 411
    ) {
        launchSafe {
            val app = getApplication<Application>()
            val lang = language.value
            val pastMonthKey = selectedPastMonthKey.value
            val currentSettings = settings.value
            val currentTxns = transactions.value
            val currentBills = bills.value
            val currentInvoices = invoices.value
            val currentGoals = savingsGoals.value
            val currentPendings = pendingTransactions.value
            val effectiveFormat = PdfPageFormat.resolveEffectiveFormat(requestedFormat, screenWidthDp)

            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val pdfBytes = FinancialStatementPdfGenerator.generateStatementPdfBytes(
                        settings = currentSettings,
                        transactions = currentTxns,
                        bills = currentBills,
                        invoices = currentInvoices,
                        savingsGoals = currentGoals,
                        period = period,
                        language = lang,
                        pendingTransactions = currentPendings,
                        selectedPastMonthKey = pastMonthKey,
                        pageFormat = effectiveFormat
                    )
                    require(pdfBytes.isNotEmpty()) { "Generated statement PDF is empty." }

                    val prefix = tr(lang, "Mengidata_Taarifa_Fedha", "Mengidata_Financial_Statement")
                    val periodToken = if (period == PeriodFilter.LAST_MONTHS) {
                        FormatUtils.resolvePastMonthKey(pastMonthKey)
                    } else {
                        period.name.lowercase()
                    }
                    val formatSuffix = if (requestedFormat == PdfPageFormat.AUTO_DEVICE || effectiveFormat == PdfPageFormat.A4_STANDARD) {
                        ""
                    } else {
                        "_${effectiveFormat.key}"
                    }
                    val filename = "${prefix}_${periodToken}${formatSuffix}_${FormatUtils.todayIso()}.pdf"

                    val dir = File(app.cacheDir, "shared_pdfs").apply { if (!exists()) mkdirs() }
                    val cachedFile = File(dir, filename)
                    cachedFile.writeBytes(pdfBytes)

                    runCatching { repository.savePdfToPublicDocuments(filename, pdfBytes) }

                    val snap = FinancialStatementPdfGenerator.computeSnapshot(
                        transactions = currentTxns,
                        bills = currentBills,
                        invoices = currentInvoices,
                        savingsGoals = currentGoals,
                        period = period,
                        pendingTransactions = currentPendings,
                        selectedPastMonthKey = pastMonthKey
                    )

                    val periodLabel = FormatUtils.periodDisplayLabel(period, lang, pastMonthKey)

                    StatementPdfPreviewState(
                        filename = filename,
                        period = period,
                        periodLabel = periodLabel,
                        pdfBytes = pdfBytes,
                        cachedFile = cachedFile,
                        entryCount = snap.periodTransactions.size,
                        fileSizeKb = ((pdfBytes.size + 1023) / 1024).coerceAtLeast(1),
                        settledCount = snap.periodTransactions.size,
                        awaitingIncomingCount = snap.pendingIncomingCount + snap.openInvoicesCount,
                        awaitingIncomingAmount = snap.pendingIncomingRemaining + snap.receivablesAmount,
                        awaitingOutgoingCount = snap.pendingOutgoingCount + snap.unpaidBillsCount,
                        awaitingOutgoingAmount = snap.pendingOutgoingRemaining + snap.unpaidBillsAmount,
                        currency = currentSettings.currency.ifBlank { "TZS" },
                        documentKind = PdfDocumentKind.STATEMENT,
                        documentTitleSw = "Taarifa ya Fedha (PDF)",
                        documentTitleEn = "Financial Statement PDF",
                        subtitleInfo = periodLabel,
                        pageFormat = requestedFormat,
                        canRegenerateFormat = true
                    )
                }
            }

            result.onSuccess { preview ->
                refreshSavedPublicPdfs()
                _statementPdfPreview.value = preview
            }.onFailure { err ->
                emitNotice(
                    tr(
                        lang,
                        "Imeshindwa kuandaa Taarifa PDF: ${err.localizedMessage ?: "hitilafu ya mfumo"}.",
                        "Failed to prepare Statement PDF: ${err.localizedMessage ?: "system error"}."
                    )
                )
            }
        }
    }

    fun openInvoicePdfPreview(
        invoiceWithItems: InvoiceWithItems,
        requestedFormat: PdfPageFormat = PdfPageFormat.AUTO_DEVICE,
        screenWidthDp: Int = 411
    ) {
        launchSafe {
            val app = getApplication<Application>()
            val lang = language.value
            val currentSettings = settings.value
            val effectiveFormat = PdfPageFormat.resolveEffectiveFormat(requestedFormat, screenWidthDp)

            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val pdfBytes = InvoicePdfGenerator.generatePdfBytes(
                        invoiceWithItems = invoiceWithItems,
                        settings = currentSettings,
                        language = lang,
                        pageFormat = effectiveFormat
                    )
                    require(pdfBytes.isNotEmpty()) { "Generated invoice PDF is empty." }

                    val safeNumber = invoiceWithItems.invoice.number.replace(Regex("[^A-Za-z0-9_-]"), "_")
                    val filePrefix = if (lang == AppLanguage.EN) "Invoice" else "Ankara"
                    val formatSuffix = if (requestedFormat == PdfPageFormat.AUTO_DEVICE || effectiveFormat == PdfPageFormat.A4_STANDARD) {
                        ""
                    } else {
                        "_${effectiveFormat.key}"
                    }
                    val filename = "${filePrefix}_${safeNumber}${formatSuffix}.pdf"

                    val dir = File(app.cacheDir, "shared_pdfs").apply { if (!exists()) mkdirs() }
                    val cachedFile = File(dir, filename)
                    cachedFile.writeBytes(pdfBytes)

                    runCatching { repository.savePdfToPublicDocuments(filename, pdfBytes) }

                    val curr = currentSettings.currency.ifBlank { "TZS" }
                    val customer = invoiceWithItems.invoice.customerName.ifBlank { "—" }
                    val totalText = FormatUtils.formatMoney(invoiceWithItems.total, curr)

                    StatementPdfPreviewState(
                        filename = filename,
                        period = selectedPeriod.value,
                        periodLabel = "#${invoiceWithItems.invoice.number}",
                        pdfBytes = pdfBytes,
                        cachedFile = cachedFile,
                        entryCount = invoiceWithItems.orderedItems.size,
                        fileSizeKb = ((pdfBytes.size + 1023) / 1024).coerceAtLeast(1),
                        currency = curr,
                        documentKind = PdfDocumentKind.INVOICE,
                        documentTitleSw = "Ankara #${invoiceWithItems.invoice.number} (PDF)",
                        documentTitleEn = "Invoice #${invoiceWithItems.invoice.number} PDF",
                        subtitleInfo = "$customer · $totalText",
                        invoiceId = invoiceWithItems.invoice.id,
                        pageFormat = requestedFormat,
                        canRegenerateFormat = true
                    )
                }
            }

            result.onSuccess { preview ->
                refreshSavedPublicPdfs()
                _statementPdfPreview.value = preview
            }.onFailure { err ->
                emitNotice(
                    tr(
                        lang,
                        "Imeshindwa kufungua Ankara PDF: ${err.localizedMessage ?: "hitilafu ya mfumo"}.",
                        "Failed to open Invoice PDF: ${err.localizedMessage ?: "system error"}."
                    )
                )
            }
        }
    }

    fun openSavedPublicPdfPreview(savedPdf: SavedPublicPdf) {
        launchSafe {
            val app = getApplication<Application>()
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val bytes = when {
                        !savedPdf.absolutePath.isNullOrBlank() && File(savedPdf.absolutePath).exists() -> {
                            File(savedPdf.absolutePath).readBytes()
                        }
                        savedPdf.contentUri != null -> {
                            app.contentResolver.openInputStream(savedPdf.contentUri)?.use { it.readBytes() }
                                ?: ByteArray(0)
                        }
                        else -> ByteArray(0)
                    }
                    require(bytes.isNotEmpty()) { "Saved PDF is empty." }

                    val safeName = if (savedPdf.displayName.endsWith(".pdf", ignoreCase = true)) {
                        savedPdf.displayName
                    } else {
                        "${savedPdf.displayName}.pdf"
                    }
                    val dir = File(app.cacheDir, "shared_pdfs").apply { if (!exists()) mkdirs() }
                    val cachedFile = File(dir, safeName)
                    cachedFile.writeBytes(bytes)

                    StatementPdfPreviewState(
                        filename = safeName,
                        pdfBytes = bytes,
                        cachedFile = cachedFile,
                        fileSizeKb = ((bytes.size + 1023) / 1024).coerceAtLeast(1),
                        documentKind = PdfDocumentKind.SAVED_PUBLIC_PDF,
                        documentTitleSw = safeName,
                        documentTitleEn = safeName,
                        subtitleInfo = savedPdf.locationLabel.ifBlank { "Documents/Mengidata/Ankara" },
                        pageFormat = PdfPageFormat.A4_STANDARD,
                        canRegenerateFormat = false
                    )
                }
            }

            result.onSuccess { preview ->
                _statementPdfPreview.value = preview
            }.onFailure {
                notifyNoPdfViewer()
            }
        }
    }

    fun changePreviewPdfFormat(newFormat: PdfPageFormat, screenWidthDp: Int) {
        val current = _statementPdfPreview.value ?: return
        if (!current.canRegenerateFormat) return
        when (current.documentKind) {
            PdfDocumentKind.STATEMENT -> {
                openStatementPdfPreview(
                    period = current.period,
                    requestedFormat = newFormat,
                    screenWidthDp = screenWidthDp
                )
            }
            PdfDocumentKind.INVOICE -> {
                val targetInv = invoices.value.firstOrNull { it.invoice.id == current.invoiceId }
                    ?: return
                openInvoicePdfPreview(
                    invoiceWithItems = targetInv,
                    requestedFormat = newFormat,
                    screenWidthDp = screenWidthDp
                )
            }
            PdfDocumentKind.SAVED_PUBLIC_PDF -> Unit
        }
    }

    fun dismissStatementPdfPreview() {
        _statementPdfPreview.value = null
    }

    fun savePreviewStatementPdfToDevice(preview: StatementPdfPreviewState) {
        launchSafe {
            val lang = language.value
            val savedUri = withContext(Dispatchers.IO) {
                runCatching {
                    if (!preview.cachedFile.exists() || preview.cachedFile.length() == 0L) {
                        preview.cachedFile.parentFile?.mkdirs()
                        preview.cachedFile.writeBytes(preview.pdfBytes)
                    }
                    repository.savePdfToPublicDocuments(preview.filename, preview.pdfBytes)
                }.getOrNull()
            }
            refreshSavedPublicPdfs()
            val msg = if (savedUri != null) {
                tr(
                    lang,
                    "✓ Taarifa PDF (${preview.filename}) imehifadhiwa kwenye Simu (Documents/Mengidata/Ankara & Download/Mengidata)!",
                    "✓ Statement PDF (${preview.filename}) saved to Phone (Documents/Mengidata/Ankara & Download/Mengidata)!"
                )
            } else {
                tr(
                    lang,
                    "✓ Taarifa PDF (${preview.filename}) imehifadhiwa!",
                    "✓ Statement PDF (${preview.filename}) saved!"
                )
            }
            showToastSafe(msg)
            emitNotice(msg)
        }
    }

    fun printPreviewStatementPdf(context: android.content.Context, preview: StatementPdfPreviewState) {
        val lang = language.value
        val ok = runCatching {
            FinancialStatementPdfGenerator.printStatementPdf(
                context = context,
                title = "${settings.value.businessName.ifBlank { "VaultLedger" }} · ${tr(lang, "Taarifa ya Fedha", "Financial Statement")}",
                pdfBytes = preview.pdfBytes
            )
        }.getOrDefault(false)
        if (!ok) {
            emitNotice(tr(lang, "Chapishaji haupatikani.", "Print service unavailable."))
        }
    }

    fun buildOpenPreviewStatementIntent(preview: StatementPdfPreviewState): Intent? {
        return buildViewPdfFileIntent(preview.filename, preview.pdfBytes)
    }

    fun buildSharePreviewStatementIntent(preview: StatementPdfPreviewState): Intent? {
        val app = getApplication<Application>()
        val lang = language.value
        val periodName = preview.periodLabel.ifBlank {
            if (lang == AppLanguage.EN) preview.period.labelEn else preview.period.labelSw
        }
        return buildSharePdfFileIntent(
            app = app,
            filename = preview.filename,
            pdfBytes = preview.pdfBytes,
            subject = "${settings.value.businessName.ifBlank { "VaultLedger" }} · ${tr(lang, "Taarifa ya Fedha", "Financial Statement")}",
            bodyText = tr(
                lang,
                "Taarifa ya fedha ya PDF ($periodName) kutoka ${settings.value.businessName.ifBlank { "VaultLedger" }}.",
                "Financial statement PDF ($periodName) from ${settings.value.businessName.ifBlank { "VaultLedger" }}."
            )
        )
    }

    fun exportFinancialStatementPdf(period: PeriodFilter = selectedPeriod.value) {
        launchSafe {
            val lang = language.value
            val pastMonthKey = selectedPastMonthKey.value
            val currentSettings = settings.value
            val currentTxns = transactions.value
            val currentBills = bills.value
            val currentInvoices = invoices.value
            val currentGoals = savingsGoals.value
            val currentPendings = pendingTransactions.value
            val prefix = tr(lang, "Mengidata_Taarifa_Fedha", "Mengidata_Financial_Statement")
            val periodToken = if (period == PeriodFilter.LAST_MONTHS) {
                FormatUtils.resolvePastMonthKey(pastMonthKey)
            } else {
                period.name.lowercase()
            }
            val filename = "${prefix}_${periodToken}_${FormatUtils.todayIso()}.pdf"

            val generated = withContext(Dispatchers.IO) {
                runCatching {
                    val pdfBytes = FinancialStatementPdfGenerator.generateStatementPdfBytes(
                        settings = currentSettings,
                        transactions = currentTxns,
                        bills = currentBills,
                        invoices = currentInvoices,
                        savingsGoals = currentGoals,
                        period = period,
                        language = lang,
                        pendingTransactions = currentPendings,
                        selectedPastMonthKey = pastMonthKey
                    )
                    require(pdfBytes.isNotEmpty()) { "Generated statement PDF is empty." }
                    runCatching { repository.savePdfToPublicDocuments(filename, pdfBytes) }
                    pdfBytes
                }
            }

            generated.onSuccess { pdfBytes ->
                refreshSavedPublicPdfs()
                val msg = tr(
                    lang,
                    "✓ Taarifa PDF ($filename) imehifadhiwa kwenye Simu (Documents/Mengidata/Ankara & Download/Mengidata)!",
                    "✓ Statement PDF ($filename) saved to Phone (Documents/Mengidata/Ankara & Download/Mengidata)!"
                )
                showToastSafe(msg)
                emitNotice(msg)
            }.onFailure { err ->
                val errMsg = tr(
                    lang,
                    "Imeshindwa kuunda Taarifa PDF: ${err.localizedMessage ?: "hitilafu ya mfumo"}.",
                    "Failed to generate Statement PDF: ${err.localizedMessage ?: "system error"}."
                )
                showToastSafe(errMsg)
                emitNotice(errMsg)
            }
        }
    }

    fun buildShareStatementPdfIntent(period: PeriodFilter = selectedPeriod.value): Intent? {
        val app = getApplication<Application>()
        val lang = language.value
        val pastMonthKey = selectedPastMonthKey.value
        val pdfBytes = runCatching {
            FinancialStatementPdfGenerator.generateStatementPdfBytes(
                settings = settings.value,
                transactions = transactions.value,
                bills = bills.value,
                invoices = invoices.value,
                savingsGoals = savingsGoals.value,
                period = period,
                language = lang,
                pendingTransactions = pendingTransactions.value,
                selectedPastMonthKey = pastMonthKey
            )
        }.getOrNull() ?: return null
        val prefix = tr(lang, "Mengidata_Taarifa_Fedha", "Mengidata_Financial_Statement")
        val periodToken = if (period == PeriodFilter.LAST_MONTHS) {
            FormatUtils.resolvePastMonthKey(pastMonthKey)
        } else {
            period.name.lowercase()
        }
        val filename = "${prefix}_${periodToken}_${FormatUtils.todayIso()}.pdf"
        val periodLabel = FormatUtils.periodDisplayLabel(period, lang, pastMonthKey)
        return buildSharePdfFileIntent(
            app = app,
            filename = filename,
            pdfBytes = pdfBytes,
            subject = "${settings.value.businessName.ifBlank { "Mengidata" }} · ${tr(lang, "Taarifa ya Fedha", "Financial Statement")}",
            bodyText = tr(
                lang,
                "Taarifa ya fedha ya PDF ($periodLabel) kutoka ${settings.value.businessName.ifBlank { "Mengidata" }}.",
                "Financial statement PDF ($periodLabel) from ${settings.value.businessName.ifBlank { "Mengidata" }}."
            )
        )
    }

    fun buildViewInvoicePdfIntent(invoiceWithItems: InvoiceWithItems): Intent? {
        val app = getApplication<Application>()
        val lang = language.value
        val pdfBytes = runCatching {
            InvoicePdfGenerator.generatePdfBytes(invoiceWithItems, settings.value, lang)
        }.getOrNull() ?: return null
        val safeNumber = invoiceWithItems.invoice.number.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val filePrefix = if (lang == AppLanguage.EN) "Invoice" else "Ankara"
        val filename = "${filePrefix}_$safeNumber.pdf"
        // Also mirror a clean application/pdf copy into Documents/Mengidata/Ankara/
        runCatching { repository.savePdfToPublicDocuments(filename, pdfBytes) }
        return buildViewPdfFileIntent(filename, pdfBytes)
    }

    fun buildViewPdfFileIntent(filename: String, pdfBytes: ByteArray): Intent? {
        if (pdfBytes.isEmpty()) return null
        val app = getApplication<Application>()
        val safeName = if (filename.endsWith(".pdf", ignoreCase = true)) filename else "$filename.pdf"
        return runCatching {
            val dir = File(app.cacheDir, "shared_pdfs").apply { if (!exists()) mkdirs() }
            val file = File(dir, safeName)
            file.writeBytes(pdfBytes)
            val uri = FileProvider.getUriForFile(app, "${app.packageName}.fileprovider", file)
            Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/pdf")
                clipData = ClipData.newRawUri("PDF", uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }.getOrNull()
    }

    fun savePublicPdfMirror(filename: String, pdfBytes: ByteArray) {
        launchSafe {
            withContext(Dispatchers.IO) {
                runCatching { repository.savePdfToPublicDocuments(filename, pdfBytes) }
            }
            refreshSavedPublicPdfs()
        }
    }

    fun savePublicReportMirror(filename: String, mimeType: String, bytes: ByteArray) {
        launchSafe {
            withContext(Dispatchers.IO) {
                runCatching { repository.saveReportToPublicDocuments(filename, mimeType, bytes) }
            }
        }
    }

    fun refreshSavedPublicPdfs() {
        launchSafe {
            val items = repository.listSavedPublicInvoicePdfs()
            _savedPublicPdfs.value = items
        }
    }

    fun deleteSavedPublicPdf(pdf: SavedPublicPdf) {
        launchSafe {
            val deleted = repository.deleteSavedPublicPdf(pdf)
            refreshSavedPublicPdfs()
            if (deleted) {
                emitNotice(tr(language.value, "PDF imefutwa kwenye hifadhi ya simu.", "PDF deleted from phone storage."))
            }
        }
    }

    fun buildViewSavedPublicPdfIntent(pdf: SavedPublicPdf): Intent? {
        val app = getApplication<Application>()
        val uri = resolvePublicPdfUri(app, pdf) ?: return null
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            clipData = ClipData.newRawUri("PDF", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    fun buildShareSavedPublicPdfIntent(pdf: SavedPublicPdf): Intent? {
        val app = getApplication<Application>()
        val uri = resolvePublicPdfUri(app, pdf) ?: return null
        return Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, pdf.displayName)
            clipData = ClipData.newRawUri("PDF", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    private fun resolvePublicPdfUri(app: Application, pdf: SavedPublicPdf): android.net.Uri? {
        if (!pdf.absolutePath.isNullOrBlank()) {
            val file = File(pdf.absolutePath)
            if (file.exists() && file.length() > 0L) {
                val fpUri = runCatching {
                    FileProvider.getUriForFile(app, "${app.packageName}.fileprovider", file)
                }.getOrNull()
                if (fpUri != null) return fpUri
            }
        }
        return pdf.contentUri
    }

    private fun buildSharePdfFileIntent(
        app: Application,
        filename: String,
        pdfBytes: ByteArray,
        subject: String,
        bodyText: String
    ): Intent? {
        if (pdfBytes.isEmpty()) return null
        return runCatching {
            val dir = File(app.cacheDir, "shared_pdfs").apply { if (!exists()) mkdirs() }
            val safeName = if (filename.endsWith(".pdf", ignoreCase = true)) filename else "$filename.pdf"
            val file = File(dir, safeName)
            file.writeBytes(pdfBytes)
            val uri = FileProvider.getUriForFile(app, "${app.packageName}.fileprovider", file)
            Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, bodyText)
                clipData = ClipData.newRawUri("PDF", uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }.getOrNull()
    }

    // --- Savings (Akiba) ---

    fun saveSavingsGoal(
        goal: SavingsGoalEntity,
        syncWithWallet: Boolean = false,
        walletMethod: String = "M-Pesa",
        initialDateIso: String = FormatUtils.todayIso()
    ) {
        launchSafe {
            val check = UniqueIdentityGuard.checkSavingsGoalTitleAvailability(
                candidateTitle = goal.title,
                existingGoals = savingsGoals.value,
                existingBills = bills.value,
                existingCategories = categories.value,
                editingGoalId = goal.id.takeIf { it.isNotBlank() }
            )
            if (check.isValidLength && !check.isAvailable) {
                emitNotice(
                    tr(
                        language.value,
                        "Marufuku kujirudia! Lengo \"${check.conflictExistingName}\" tayari lipo kwenye mfumo.",
                        "Duplicate forbidden! Goal \"${check.conflictExistingName}\" already exists."
                    )
                )
                return@launchSafe
            }
            repository.saveSavingsGoal(
                goal = goal,
                syncWithWallet = syncWithWallet,
                walletMethod = walletMethod,
                initialDateIso = initialDateIso
            )
            refreshStorageStatus()
            emitNotice(tr(language.value, "Lengo la akiba limehifadhiwa.", "Savings goal saved."))
        }
    }

    fun deleteSavingsGoal(goalId: String) {
        launchSafe {
            val deleted = repository.deleteSavingsGoal(goalId)
            if (deleted) {
                refreshStorageStatus()
                emitNotice(
                    tr(
                        language.value,
                        "Lengo la akiba limehamishwa kwenye Kikapu cha Urejeshaji.",
                        "Savings goal moved to Recovery Vault."
                    )
                )
            } else {
                emitNotice(
                    tr(
                        language.value,
                        "Rekodi za nyuma za akiba lazima zibaki hadi lengo litakapokamilika.",
                        "Past savings records must stay until the goal is completed."
                    )
                )
            }
        }
    }

    fun recordSavingsTransaction(
        goalId: String,
        type: String,
        amount: Double,
        note: String,
        partyName: String = "",
        syncWithWallet: Boolean = false,
        walletMethod: String = "M-Pesa",
        dateIso: String = FormatUtils.todayIso()
    ) {
        launchSafe {
            repository.recordSavingsTransaction(
                goalId = goalId,
                type = type,
                amount = amount,
                note = note,
                partyName = partyName,
                method = walletMethod,
                syncWithWallet = syncWithWallet,
                dateIso = dateIso
            )
            refreshStorageStatus()
            val goal = savingsGoals.value.firstOrNull { it.id == goalId }
            if (goal != null) {
                val newTotal = if (type == "deposit") goal.currentAmount + amount else (goal.currentAmount - amount).coerceAtLeast(0.0)
                notificationManager.notifySavingsActivity(
                    goalName = goal.title,
                    amount = amount,
                    newTotal = newTotal,
                    targetAmount = goal.targetAmount,
                    isDeposit = type == "deposit",
                    currency = settings.value.currency.ifBlank { "TZS" },
                    language = language.value
                )
            }
            val msg = if (type == "deposit") {
                if (syncWithWallet) {
                    tr(language.value, "Akiba imeongezwa na kukatwa kutoka $walletMethod.", "Deposit recorded & deducted from $walletMethod.")
                } else {
                    tr(language.value, "Akiba imeongezwa bila kukata Wallet.", "Savings deposit recorded without touching Wallet.")
                }
            } else {
                if (syncWithWallet) {
                    tr(language.value, "Akiba imetolewa na kuingizwa $walletMethod.", "Withdrawal recorded & credited to $walletMethod.")
                } else {
                    tr(language.value, "Akiba imetolewa bila kubadili Wallet.", "Savings withdrawal recorded without touching Wallet.")
                }
            }
            emitNotice(msg)
        }
    }

    // --- Settings & Backups ---

    fun saveBusinessSettings(updated: BusinessSettingsEntity) {
        launchSafe {
            repository.saveSettings(updated)
            emitNotice(tr(language.value, "Mipangilio imehifadhiwa.", "Settings saved."))
        }
    }

    fun setCurrency(currencyCode: String) {
        val targetCode = FormatUtils.normalizeCurrencyCode(currencyCode)
        val currentRaw = settings.value.currency.trim()
        if (currentRaw.equals(targetCode, ignoreCase = true)) return
        val option = FormatUtils.findCurrency(targetCode)
        launchSafe {
            repository.saveSettings(settings.value.copy(currency = targetCode))
            refreshStorageStatus()
            emitNotice(
                tr(
                    language.value,
                    "Sarafu ni ${option.symbol}",
                    "Currency set to ${option.symbol}"
                )
            )
        }
    }

    fun exportBackupJson() {
        launchSafe {
            val json = withContext(Dispatchers.IO) { repository.exportBackupJson() }
            requestSafExport(
                PendingFileExport(
                    filename = "Mengidata_Backup_${FormatUtils.todayIso()}.json",
                    mimeType = "application/json",
                    bytes = json.toByteArray(Charsets.UTF_8)
                )
            )
        }
    }

    fun exportColorExcelReport() {
        launchSafe {
            val app = getApplication<Application>()
            val lang = language.value
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val bundle = repository.exportColorExcelBundle(lang)
                    require(bundle.xlsxBytes.isNotEmpty()) { "Generated Excel workbook is empty." }
                    val dir = File(app.cacheDir, "shared_reports").apply { if (!exists()) mkdirs() }
                    val cachedFile = File(dir, bundle.filename)
                    cachedFile.writeBytes(bundle.xlsxBytes)
                    runCatching {
                        repository.saveReportToPublicDocuments(
                            bundle.filename,
                            bundle.mimeType,
                            bundle.xlsxBytes
                        )
                    }
                    ExcelReportPreviewState(
                        filename = bundle.filename,
                        mimeType = bundle.mimeType,
                        xlsxBytes = bundle.xlsxBytes,
                        cachedFile = cachedFile,
                        sheets = bundle.sheets,
                        fileSizeKb = ((bundle.xlsxBytes.size + 1023) / 1024).coerceAtLeast(1),
                        executiveSummary = bundle.summary
                    )
                }
            }
            result.onSuccess { preview ->
                _excelReportPreview.value = preview
            }.onFailure { err ->
                emitNotice(
                    tr(
                        lang,
                        "Imeshindwa kuunda ripoti ya Excel: ${err.localizedMessage ?: "hitilafu"}.",
                        "Failed to generate Excel report: ${err.localizedMessage ?: "error"}."
                    )
                )
            }
        }
    }

    fun dismissExcelReportPreview() {
        _excelReportPreview.value = null
    }

    fun savePreviewExcelReportToDevice(preview: ExcelReportPreviewState) {
        launchSafe {
            val lang = language.value
            val savedUri = withContext(Dispatchers.IO) {
                runCatching {
                    repository.saveReportToPublicDocuments(preview.filename, preview.mimeType, preview.xlsxBytes)
                }.getOrNull()
            }
            val msg = if (savedUri != null) {
                tr(
                    lang,
                    "✓ Ripoti ya Excel (${preview.filename}) imehifadhiwa kwenye Simu (Documents/Mengidata/Ripoti & Download/Mengidata)!",
                    "✓ Excel Report (${preview.filename}) saved to Phone (Documents/Mengidata/Ripoti & Download/Mengidata)!"
                )
            } else {
                tr(
                    lang,
                    "✓ Ripoti ya Excel (${preview.filename}) imehifadhiwa!",
                    "✓ Excel Report (${preview.filename}) saved!"
                )
            }
            showToastSafe(msg)
            emitNotice(msg)
        }
    }

    fun buildOpenPreviewExcelIntent(preview: ExcelReportPreviewState): Intent? {
        if (preview.xlsxBytes.isEmpty()) return null
        val app = getApplication<Application>()
        return runCatching {
            val dir = File(app.cacheDir, "shared_reports").apply { if (!exists()) mkdirs() }
            val file = File(dir, preview.filename)
            if (!file.exists() || file.length() == 0L) {
                file.writeBytes(preview.xlsxBytes)
            }
            val uri = FileProvider.getUriForFile(app, "${app.packageName}.fileprovider", file)
            Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, preview.mimeType)
                clipData = ClipData.newRawUri("Excel", uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }.getOrNull()
    }

    fun buildSharePreviewExcelIntent(preview: ExcelReportPreviewState): Intent? {
        if (preview.xlsxBytes.isEmpty()) return null
        val app = getApplication<Application>()
        val lang = language.value
        return runCatching {
            val dir = File(app.cacheDir, "shared_reports").apply { if (!exists()) mkdirs() }
            val file = File(dir, preview.filename)
            if (!file.exists() || file.length() == 0L) {
                file.writeBytes(preview.xlsxBytes)
            }
            val uri = FileProvider.getUriForFile(app, "${app.packageName}.fileprovider", file)
            Intent(Intent.ACTION_SEND).apply {
                type = preview.mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(
                    Intent.EXTRA_SUBJECT,
                    "${settings.value.businessName.ifBlank { "VaultLedger" }} · ${tr(lang, "Ripoti ya Excel", "Excel Financial Report")}"
                )
                putExtra(
                    Intent.EXTRA_TEXT,
                    tr(
                        lang,
                        "Ripoti ya Excel (.xlsx) yenye kurasa 6 kutoka ${settings.value.businessName.ifBlank { "VaultLedger" }}.",
                        "Color-coded 6-tab Excel (.xlsx) report from ${settings.value.businessName.ifBlank { "VaultLedger" }}."
                    )
                )
                clipData = ClipData.newRawUri("Excel", uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }.getOrNull()
    }

    fun exportTransactionsCsv() {
        launchSafe {
            val csv = withContext(Dispatchers.IO) { repository.exportTransactionsCsv(language.value) }
            requestSafExport(
                PendingFileExport(
                    filename = "Mengidata_Miamala_Pekee_${FormatUtils.todayIso()}.csv",
                    mimeType = "text/csv",
                    bytes = csv.toByteArray(Charsets.UTF_8)
                )
            )
        }
    }

    fun exportBillsCsv() {
        launchSafe {
            val csv = withContext(Dispatchers.IO) { repository.exportBillsCsv(language.value) }
            requestSafExport(
                PendingFileExport(
                    filename = "Mengidata_Bili_Pekee_${FormatUtils.todayIso()}.csv",
                    mimeType = "text/csv",
                    bytes = csv.toByteArray(Charsets.UTF_8)
                )
            )
        }
    }

    fun exportSavingsCsv() {
        launchSafe {
            val csv = withContext(Dispatchers.IO) { repository.exportSavingsCsv(language.value) }
            requestSafExport(
                PendingFileExport(
                    filename = "Mengidata_Akiba_Pekee_${FormatUtils.todayIso()}.csv",
                    mimeType = "text/csv",
                    bytes = csv.toByteArray(Charsets.UTF_8)
                )
            )
        }
    }

    fun exportMasterSeparatedCsv() {
        launchSafe {
            val csv = withContext(Dispatchers.IO) { repository.exportMasterSeparatedCsv(language.value) }
            requestSafExport(
                PendingFileExport(
                    filename = "Mengidata_Ripoti_Tenganishwa_${FormatUtils.todayIso()}.csv",
                    mimeType = "text/csv",
                    bytes = csv.toByteArray(Charsets.UTF_8)
                )
            )
        }
    }

    fun exportCategoryAnalyticsCsv(period: PeriodFilter = selectedPeriod.value) {
        launchSafe {
            val pastMonthKey = selectedPastMonthKey.value
            val csv = withContext(Dispatchers.IO) {
                repository.exportCategoryAnalyticsCsv(period, language.value, pastMonthKey)
            }
            val periodToken = if (period == PeriodFilter.LAST_MONTHS) {
                "_${FormatUtils.resolvePastMonthKey(pastMonthKey)}"
            } else {
                ""
            }
            requestSafExport(
                PendingFileExport(
                    filename = "Mengidata_Uchambuzi_Makundi${periodToken}_${FormatUtils.todayIso()}.csv",
                    mimeType = "text/csv",
                    bytes = csv.toByteArray(Charsets.UTF_8)
                )
            )
        }
    }

    // --- Transaction Categories CRUD ---

    fun saveCategory(category: TransactionCategoryEntity, previousName: String? = null) {
        launchSafe {
            val check = UniqueIdentityGuard.checkCategoryNameAvailability(
                candidateName = category.name,
                existingCategories = categories.value,
                existingBills = bills.value,
                existingGoals = savingsGoals.value,
                editingCategoryId = category.id.takeIf { it.isNotBlank() }
            )
            if (check.isValidLength && !check.isAvailable) {
                emitNotice(
                    tr(
                        language.value,
                        "Marufuku kundi kujirudia! \"${check.conflictExistingName}\" tayari lipo (${check.conflictEntityLabelSw}).",
                        "Duplicate category forbidden! \"${check.conflictExistingName}\" already exists (${check.conflictEntityLabelEn})."
                    )
                )
                return@launchSafe
            }
            runCatching {
                repository.saveCategory(category, previousName)
            }.onSuccess { saved ->
                emitNotice(
                    tr(
                        language.value,
                        "Kundi \"${saved.name}\" limehifadhiwa.",
                        "Category \"${saved.name}\" saved."
                    )
                )
            }.onFailure {
                emitNotice(
                    tr(
                        language.value,
                        "Kundi lenye jina hili tayari lipo.",
                        "A category with this name already exists."
                    )
                )
            }
        }
    }

    fun deleteCategory(categoryId: String, reassignToCategory: String? = null) {
        launchSafe {
            repository.deleteCategory(categoryId, reassignToCategory)
            emitNotice(
                tr(
                    language.value,
                    "Kundi limeondolewa na miamala imehamishwa salama.",
                    "Category removed and transactions reassigned safely."
                )
            )
        }
    }

    fun restoreDefaultCategories() {
        launchSafe {
            val count = withContext(Dispatchers.IO) { repository.restoreDefaultCategories() }
            emitNotice(
                if (count > 0) {
                    tr(
                        language.value,
                        "Makundi $count ya msingi yamerudishwa kwenye mfumo.",
                        "$count default categories restored."
                    )
                } else {
                    tr(
                        language.value,
                        "Makundi yote ya msingi tayari yapo kwenye mfumo.",
                        "All default categories are already present."
                    )
                }
            )
        }
    }

    fun setAutoPhoneBackupEnabled(enabled: Boolean) {
        prefs.setAutoPhoneBackupEnabled(enabled)
        if (enabled) {
            AndroidSystemBackupScheduler.ensurePeriodicBackupScheduled(getApplication())
            AndroidSystemBackupScheduler.scheduleImmediateBackup(getApplication(), delayMs = 800L)
            launchSafe {
                val ok = repository.persistSafetySnapshot(force = true)
                refreshStorageStatus()
                if (ok) {
                    emitNotice(
                        tr(
                            language.value,
                            "Hifadhi ya kiotomatiki (Simu + Android System) imewashwa na data zimehifadhiwa!",
                            "Auto backup (Phone + Android System) enabled and synced!"
                        )
                    )
                }
            }
        } else {
            emitNotice(
                tr(
                    language.value,
                    "Hifadhi ya kiotomatiki kwenye simu imesimamishwa.",
                    "Auto phone storage backup paused."
                )
            )
        }
    }

    fun setCustomBackupFolderUri(uriString: String) {
        repository.setCustomBackupFolderUri(uriString)
        launchSafe {
            val ok = repository.syncToPhoneStorageNow()
            refreshStorageStatus()
            if (ok) {
                emitNotice(
                    tr(
                        language.value,
                        "Folda ya hifadhi ya simu imeunganishwa na data zimehifadhiwa kiotomatiki!",
                        "Phone storage folder linked and synced automatically!"
                    )
                )
            }
        }
    }

    fun onAllMandatorySystemPermissionsReady() {
        if (!prefs.autoPhoneBackupEnabled.value) {
            prefs.setAutoPhoneBackupEnabled(true)
        }
        launchSafe(Dispatchers.IO) {
            runCatching {
                AndroidSystemBackupScheduler.ensurePeriodicBackupScheduled(getApplication())
                val restored = repository.tryAutoRestoreAfterStorageAccessGranted()
                if (restored) {
                    emitNotice(
                        tr(
                            language.value,
                            "Data zako zote zimerejeshwa kiotomatiki kutoka hifadhi ya simu!",
                            "All your records were automatically restored from phone storage!"
                        )
                    )
                } else if (!repository.isDatabaseOnlyDemoOrEmpty()) {
                    repository.persistSafetySnapshot(force = false)
                }
                refreshStorageStatus()
            }
        }
    }

    fun autoBackupOnBackground() {
        if (!prefs.autoPhoneBackupEnabled.value) return
        AndroidSystemBackupScheduler.scheduleImmediateBackup(getApplication(), delayMs = 800L)
        repository.persistSafetySnapshotNonCancellable(force = false)
    }

    fun syncDatabaseToPhoneStorage() {
        launchSafe {
            AndroidSystemBackupScheduler.ensurePeriodicBackupScheduled(getApplication())
            val demoWithExistingReal = withContext(Dispatchers.IO) {
                repository.isDatabaseOnlyDemoOrEmpty() && repository.hasExistingRealPublicBackup()
            }
            if (demoWithExistingReal) {
                refreshStorageStatus()
                emitNotice(
                    tr(
                        language.value,
                        "Nakala yako halisi ya zamani imepatikana kwenye simu! Bonyeza 'Rejesha kutoka Hifadhi ya Simu' kuirudisha badala ya kuifuta.",
                        "Your real previous backup exists on phone storage! Tap 'Restore from Phone Storage' to recover it safely."
                    )
                )
                return@launchSafe
            }

            val ok = repository.syncToPhoneStorageNow()
            refreshStorageStatus()
            val status = phoneStorageStatus.value
            val publicSynced = status.hasPublicDocumentsBackup || status.hasDownloadMirrorBackup || status.hasCustomFolderBackup
            if (ok && publicSynced) {
                emitNotice(
                    tr(
                        language.value,
                        "Imesawazishwa salama kwenye Simu (Documents/Mengidata + Download/VaultLedger) na Android System Backup!",
                        "Safely synced to Phone Storage (Documents/Mengidata + Download/VaultLedger) & Android System Backup!"
                    )
                )
            } else if (ok) {
                emitNotice(
                    tr(
                        language.value,
                        "Imehifadhiwa kwenye Android Backup. Washa 'All Files Access' ili kuhifadhi pia kwenye Documents/Mengidata.",
                        "Saved to Android Backup. Enable 'All Files Access' to also mirror to Documents/Mengidata."
                    )
                )
            } else {
                emitNotice(
                    tr(
                        language.value,
                        "Imeshindwa kuhifadhi nakala. Hakikisha ruhusa ya Hifadhi Kamili (Storage Manager) imewashwa.",
                        "Failed to sync backup. Please ensure All Files Access (Storage Manager) is enabled."
                    )
                )
            }
        }
    }

    fun restoreDeletedRecord(trashId: String) {
        launchSafe {
            val ok = repository.restoreDeletedRecord(trashId)
            refreshStorageStatus()
            if (ok) {
                emitNotice(
                    tr(
                        language.value,
                        "Rekodi imerejeshwa kikamilifu kwenye mfumo!",
                        "Record restored to the database!"
                    )
                )
            }
        }
    }

    fun permanentlyDeleteTrashRecord(trashId: String) {
        launchSafe {
            repository.permanentlyDeleteTrashRecord(trashId)
            emitNotice(tr(language.value, "Rekodi imeondolewa kabisa.", "Record permanently removed."))
        }
    }

    fun emptyTrash() {
        launchSafe {
            repository.emptyTrash()
            emitNotice(tr(language.value, "Kikapu cha urejeshaji kimesafishwa.", "Recovery Vault emptied."))
        }
    }

    fun dismissRestorePrompt() {
        prefs.setRestorePromptDismissed(true)
    }

    fun restoreLatestSafetySnapshot() {
        launchSafe {
            val ok = repository.restoreLatestSafetySnapshot()
            refreshStorageStatus()
            if (ok) {
                emitNotice(tr(language.value, "Hesabu zote zimerejeshwa kutoka hifadhi ya simu!", "All records restored from phone storage backup!"))
            } else {
                emitNotice(
                    tr(
                        language.value,
                        "Hakuna faili la nakala rudufu lililopatikana bado. Hakikisha umeruhusu 'All Files Access' (Storage Manager).",
                        "No backup file found yet. Ensure 'All Files Access' (Storage Manager) is granted."
                    )
                )
            }
        }
    }

    fun importBackupJson(jsonText: String) {
        launchSafe {
            runCatching { repository.importBackupJson(jsonText) }
                .onSuccess {
                    repository.reconcileLedgerIntegrity()
                    repository.persistSafetySnapshot()
                    refreshStorageStatus()
                    emitNotice(tr(language.value, "Nakala rudufu imerejeshwa kikamilifu.", "Backup restored successfully."))
                }
                .onFailure {
                    emitNotice(tr(language.value, "Faili la nakala rudufu si sahihi.", "Invalid Mengidata backup JSON file."))
                }
        }
    }

    fun loadDemoData() {
        launchSafe {
            repository.loadDemoData()
            repository.persistSafetySnapshot()
            refreshStorageStatus()
            emitNotice(tr(language.value, "Data ya mfano imepakiwa.", "Sample business data loaded."))
        }
    }

    fun clearAllFinancialData() {
        launchSafe {
            repository.clearFinancialData()
            refreshStorageStatus()
            emitNotice(
                tr(
                    language.value,
                    "Data zimefutwa — nakala ya dharura imehifadhiwa kwenye hifadhi ya simu.",
                    "Financial data cleared — an emergency backup was saved to phone storage."
                )
            )
        }
    }

    // --- Hardened Android 12+ Update System ---

    fun setAutoUpdateEnabled(enabled: Boolean) {
        prefs.setAutoUpdateEnabled(enabled)
        if (enabled) {
            checkForUpdates(silentIfUpToDate = false)
        }
    }

    fun checkForUpdates(silentIfUpToDate: Boolean = false, autoDownload: Boolean = false) {
        val current = _updateState.value
        if (current is UpdateUiState.Checking ||
            current is UpdateUiState.Downloading ||
            current is UpdateUiState.Verifying ||
            current is UpdateUiState.Installing
        ) {
            return
        }
        updateCheckJob?.cancel()
        updateCheckJob = launchSafe {
            _updateState.value = UpdateUiState.Checking
            try {
                val checkResult = withTimeout(16_000L) {
                    updateManager.checkForUpdate()
                }
                checkResult
                    .onSuccess { info ->
                        prefs.recordUpdateCheckTime()
                        if (info == null) {
                            lastUpdateInfo = null
                            _updateState.value = if (silentIfUpToDate) {
                                UpdateUiState.Idle
                            } else {
                                UpdateUiState.UpToDate(updateManager.currentVersionName)
                            }
                        } else {
                            lastUpdateInfo = info
                            val cachedApk = updateManager.findValidCachedApk(info)
                            if (cachedApk != null) {
                                lastVerifiedApkPath = cachedApk.absolutePath
                                _updateState.value = UpdateUiState.ReadyToInstall(info, cachedApk.absolutePath)
                            } else if (autoDownload) {
                                // Quietly download & verify in background during auto-checks (never ambush user with system install sheet)
                                startUpdateDownloadAndInstall(
                                    info = info,
                                    installImmediately = !silentIfUpToDate
                                )
                            } else {
                                _updateState.value = UpdateUiState.Available(info)
                            }
                        }
                    }
                    .onFailure { err ->
                        if (silentIfUpToDate) {
                            _updateState.value = UpdateUiState.Idle
                        } else {
                            _updateState.value = UpdateUiState.Error(
                                err.message ?: tr(language.value, "Imeshindwa kukagua sasisho.", "Failed to check for updates.")
                            )
                        }
                    }
            } catch (_: TimeoutCancellationException) {
                _updateState.value = if (silentIfUpToDate) {
                    UpdateUiState.Idle
                } else {
                    UpdateUiState.Error(
                        tr(
                            language.value,
                            "Muda wa kukagua sasisho umeisha — kagua mtandao wako kisha jaribu tena.",
                            "Update check timed out — check your internet connection and try again."
                        )
                    )
                }
            } catch (ce: CancellationException) {
                if (_updateState.value is UpdateUiState.Checking) {
                    _updateState.value = UpdateUiState.Idle
                }
                throw ce
            } finally {
                updateCheckJob = null
            }
        }
    }

    fun startUpdateDownloadAndInstall(info: UpdateInfo, installImmediately: Boolean = true) {
        lastUpdateInfo = info
        directFallbackAttempted = false
        updateCheckJob?.cancel()
        updateCheckJob = null
        installWatchdogJob?.cancel()
        installWatchdogJob = null
        updateDownloadJob?.cancel()
        updateDownloadJob = launchSafe {
            try {
                // Proactively sync the database to phone storage (Documents/Mengidata) before updating
                runCatching { repository.syncToPhoneStorageNow() }
                refreshStorageStatus()

                // Reuse already-downloaded & verified APK if present so retries & permission returns are instant
                val cachedApk = updateManager.findValidCachedApk(info)
                val verifiedApk: File = if (cachedApk != null) {
                    cachedApk
                } else {
                    val perf = devicePerformance.value
                    _updateState.value = UpdateUiState.Downloading(
                        info = info,
                        progressPercent = 0,
                        downloadedBytes = 0L,
                        totalBytes = info.expectedSizeBytes,
                        speedBytesPerSec = 0L,
                        etaSeconds = -1L,
                        activeStreams = perf.downloadParallelStreams,
                        isResumed = false
                    )
                    val downloadResult = updateManager.downloadAndVerifyApk(
                        info = info,
                        maxParallelStreams = perf.downloadParallelStreams,
                        ioBufferBytes = perf.downloadBufferBytes,
                        onProgress = { progress ->
                            _updateState.value = UpdateUiState.Downloading(
                                info = info,
                                progressPercent = progress.percent,
                                downloadedBytes = progress.downloadedBytes,
                                totalBytes = progress.totalBytes,
                                speedBytesPerSec = progress.speedBytesPerSec,
                                etaSeconds = progress.etaSeconds,
                                activeStreams = progress.activeStreams,
                                isResumed = progress.resumedFromBytes > 0L
                            )
                        },
                        onVerifying = {
                            _updateState.value = UpdateUiState.Verifying(info)
                        }
                    )
                    downloadResult.getOrElse { err ->
                        _updateState.value = UpdateUiState.Error(
                            message = err.message ?: tr(language.value, "Imeshindwa kupakua au kuthibitisha APK.", "Download or signature verification failed."),
                            retryInfo = info
                        )
                        return@launchSafe
                    }
                }

                lastVerifiedApkPath = verifiedApk.absolutePath

                // Pre-check signing certificate match before asking Android PackageInstaller
                val certMatches = updateManager.hasMatchingSigningCertificate(verifiedApk)
                if (!certMatches) {
                    handleSignatureConflictRecovery(
                        reason = tr(
                            language.value,
                            "Saini ya toleo lililopo simuni ni tofauti na toleo jipya v${info.version}.",
                            "The installed build uses a different signing key than v${info.version}."
                        ),
                        apkPath = verifiedApk.absolutePath,
                        info = info
                    )
                    return@launchSafe
                }

                if (!installImmediately) {
                    // Ready for one-tap installation whenever the user chooses
                    _updateState.value = UpdateUiState.ReadyToInstall(info, verifiedApk.absolutePath)
                    return@launchSafe
                }

                // APK is already downloaded & verified! Check install permission right before installation.
                if (!updateManager.canRequestPackageInstalls()) {
                    _updateState.value = UpdateUiState.PermissionRequired(info, isApkDownloaded = true)
                    return@launchSafe
                }

                _updateState.value = UpdateUiState.Installing(info, verifiedApk.absolutePath)
                armInstallWatchdog(info, verifiedApk.absolutePath)
                updateManager.installVerifiedApk(verifiedApk)
                    .onFailure {
                        // Automatically fall back to native FileProvider ACTION_VIEW APK installer
                        installWatchdogJob?.cancel()
                        installWatchdogJob = null
                        directFallbackAttempted = true
                        launchDirectApkInstall(verifiedApk.absolutePath)
                    }
            } catch (ce: CancellationException) {
                // Restore Available state cleanly when user taps Cancel
                _updateState.value = UpdateUiState.Available(info)
                throw ce
            }
        }
    }

    private fun armInstallWatchdog(info: UpdateInfo, apkPath: String) {
        installWatchdogJob?.cancel()
        installWatchdogJob = launchSafe {
            delay(5_000L)
            val stillInstalling = _updateState.value as? UpdateUiState.Installing ?: return@launchSafe
            if (stillInstalling.info.version != info.version) return@launchSafe

            // OEM silently dropped PackageInstaller broadcast -> auto-launch direct native APK installer
            if (!directFallbackAttempted && File(apkPath).exists()) {
                directFallbackAttempted = true
                runCatching {
                    _installLaunchRequests.tryEmit(updateManager.buildDirectApkInstallIntent(File(apkPath)))
                }
            }

            // Never stay stuck on Installing indefinitely if the user stays inside the app
            delay(4_500L)
            val finalState = _updateState.value as? UpdateUiState.Installing ?: return@launchSafe
            if (finalState.info.version == info.version) {
                if (File(apkPath).exists()) {
                    _updateState.value = UpdateUiState.ReadyToInstall(info, apkPath)
                } else {
                    _updateState.value = UpdateUiState.Available(info)
                }
            }
        }
    }

    fun installReadyUpdate(info: UpdateInfo, apkPath: String) {
        lastUpdateInfo = info
        if (apkPath.isNotBlank()) {
            lastVerifiedApkPath = apkPath
        }
        startUpdateDownloadAndInstall(info, installImmediately = true)
    }

    fun cancelPendingInstall() {
        updateCheckJob?.cancel()
        updateCheckJob = null
        installWatchdogJob?.cancel()
        installWatchdogJob = null
        updateDownloadJob?.cancel()
        updateDownloadJob = null
        val info = lastUpdateInfo
        val cachedPath = lastVerifiedApkPath?.takeIf { File(it).exists() }
        _updateState.value = when {
            info != null && cachedPath != null -> UpdateUiState.ReadyToInstall(info, cachedPath)
            info != null -> UpdateUiState.Available(info)
            else -> UpdateUiState.Idle
        }
    }

    fun clearUpdateCache() {
        launchSafe(Dispatchers.IO) {
            val freedBytes = updateManager.clearUpdateCache()
            lastVerifiedApkPath = null
            val current = _updateState.value
            if (current is UpdateUiState.ReadyToInstall) {
                _updateState.value = UpdateUiState.Available(current.info)
            }
            val freedMb = freedBytes / (1024.0 * 1024.0)
            val msg = if (freedBytes > 0L) {
                tr(
                    language.value,
                    String.format(java.util.Locale.US, "Cache ya masasisho imesafishwa (%.1f MB zimepatikana).", freedMb),
                    String.format(java.util.Locale.US, "Update cache cleared (%.1f MB freed).", freedMb)
                )
            } else {
                tr(
                    language.value,
                    "Cache ya masasisho tayari ni safi.",
                    "Update cache is already clean."
                )
            }
            emitNotice(msg)
        }
    }

    private suspend fun handleSignatureConflictRecovery(
        reason: String,
        apkPath: String?,
        info: UpdateInfo?
    ) {
        val version = info?.version ?: "latest"
        // Guarantee user's financial data is backed up AND copy the verified APK to public Downloads/Mengidata/
        runCatching { repository.syncToPhoneStorageNow() }
        val savedName = if (!apkPath.isNullOrBlank()) {
            updateManager.saveApkToPublicDownloads(File(apkPath), version)
        } else {
            null
        }
        val guidance = if (savedName != null) {
            tr(
                language.value,
                "$reason Data zako zimehifadhiwa salama kwenye Documents/Mengidata na faili la $savedName limehifadhiwa kwenye Downloads/Mengidata. Bonyeza 'Ondoa Toleo la Zamani' kisha fungua $savedName kwenye Downloads — data zako zitarudi zenyewe!",
                "$reason Your data is safely backed up in Documents/Mengidata and $savedName has been saved to Downloads/Mengidata. Tap 'Uninstall Old Version' then open $savedName from Downloads — your data will auto-restore!"
            )
        } else {
            tr(
                language.value,
                "$reason Data zako zimehifadhiwa salama kwenye Documents/Mengidata — ondoa toleo la zamani kisha sakinisha Mengidata.apk mpya.",
                "$reason Your data is safely backed up in Documents/Mengidata — uninstall the old version then install the new Mengidata.apk."
            )
        }
        _updateState.value = UpdateUiState.Error(
            message = guidance,
            retryInfo = info,
            cachedApkPath = apkPath?.takeIf { File(it).exists() },
            isSignatureConflict = true,
            savedDownloadsName = savedName
        )
    }

    fun launchDirectApkInstall(apkPath: String) {
        val file = File(apkPath)
        val info = lastUpdateInfo
        if (!updateManager.canRequestPackageInstalls()) {
            if (info != null) {
                _updateState.value = UpdateUiState.PermissionRequired(info, isApkDownloaded = file.exists())
            }
            return
        }
        if (!file.exists()) {
            if (info != null) {
                startUpdateDownloadAndInstall(info)
            }
            return
        }
        if (info != null) {
            _updateState.value = UpdateUiState.Installing(info, apkPath)
        }
        runCatching {
            _installLaunchRequests.tryEmit(updateManager.buildDirectApkInstallIntent(file))
        }.onFailure { err ->
            _updateState.value = UpdateUiState.Error(
                message = err.message ?: tr(language.value, "Imeshindwa kufungua kisakinishi cha Android.", "Failed to open Android APK installer."),
                retryInfo = info,
                cachedApkPath = apkPath
            )
        }
    }

    fun fallbackToDirectInstallIfAvailable() {
        val apkPath = lastVerifiedApkPath
        if (!apkPath.isNullOrBlank() && File(apkPath).exists() && !directFallbackAttempted) {
            directFallbackAttempted = true
            launchDirectApkInstall(apkPath)
        }
    }

    fun openUninstallOldApp(): Intent = updateManager.buildUninstallSelfIntent()

    fun cancelUpdateDownload() {
        updateCheckJob?.cancel()
        updateCheckJob = null
        installWatchdogJob?.cancel()
        installWatchdogJob = null
        updateDownloadJob?.cancel()
        updateDownloadJob = null
        val info = lastUpdateInfo
        val cachedPath = lastVerifiedApkPath?.takeIf { File(it).exists() }
        _updateState.value = when {
            info != null && cachedPath != null -> UpdateUiState.ReadyToInstall(info, cachedPath)
            info != null -> UpdateUiState.Available(info)
            else -> UpdateUiState.Idle
        }
    }

    fun onResumeCheckInstallPermission() {
        refreshUninstallProtectionStatus()
        val now = System.currentTimeMillis()
        val prevStorageGranted = _phonePermissions.value.storageManagerGranted
        val hasBackup = phoneStorageStatus.value.hasAnyBackup
        launchSafe(Dispatchers.IO) {
            val snapshot = notificationManager.getPermissionsSnapshot(hasBackup)
            _phonePermissions.value = snapshot
            val permissionChanged = snapshot.storageManagerGranted != prevStorageGranted
            if (snapshot.storageManagerGranted && (permissionChanged || prefs.pendingReinstallRestore.value)) {
                val restored = repository.tryAutoRestoreAfterStorageAccessGranted()
                if (restored) {
                    emitNotice(
                        tr(
                            language.value,
                            "Data zako zote zimerejeshwa kiotomatiki kutoka Documents/Mengidata!",
                            "All your records were automatically restored from Documents/Mengidata!"
                        )
                    )
                } else if (permissionChanged && !repository.isDatabaseOnlyDemoOrEmpty()) {
                    // User just enabled All Files Access on an active install -> mirror real data to public storage immediately!
                    repository.syncToPhoneStorageNow()
                }
            }
            if (permissionChanged || now - lastResumeRefreshMs >= 4_000L) {
                lastResumeRefreshMs = now
                refreshStorageStatus()
                refreshSavedPublicPdfs()
                computeAndUpdateSystemHealthLocked()
            }
            val state = _updateState.value
            if (state is UpdateUiState.PermissionRequired && updateManager.canRequestPackageInstalls()) {
                withContext(Dispatchers.Main) {
                    // Automatically install the already-downloaded APK as soon as "Allow from this source" is enabled
                    startUpdateDownloadAndInstall(state.info, installImmediately = true)
                }
            } else if (state is UpdateUiState.Installing) {
                installWatchdogJob?.cancel()
                installWatchdogJob = null
                // User returned from Android's system install sheet without completing installation -> never leave UI stuck!
                val candidatePath = (state.apkPath ?: lastVerifiedApkPath)?.takeIf { File(it).exists() }
                if (AppUpdateManager.compareVersions(state.info.version, updateManager.currentVersionName) <= 0) {
                    _updateState.value = UpdateUiState.Success(state.info.version)
                } else if (candidatePath != null) {
                    _updateState.value = UpdateUiState.ReadyToInstall(state.info, candidatePath)
                } else {
                    _updateState.value = UpdateUiState.Available(state.info)
                }
            } else if (state is UpdateUiState.Idle && prefs.shouldAutoCheckUpdates()) {
                withContext(Dispatchers.Main) {
                    checkForUpdates(silentIfUpToDate = true, autoDownload = true)
                }
            }
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        prefs.setNotificationsEnabled(enabled)
        refreshPhonePermissions()
    }

    fun setBillAlertsEnabled(enabled: Boolean) = prefs.setBillAlertsEnabled(enabled)

    fun setTransactionAlertsEnabled(enabled: Boolean) = prefs.setTransactionAlertsEnabled(enabled)

    fun setSavingsAlertsEnabled(enabled: Boolean) = prefs.setSavingsAlertsEnabled(enabled)

    fun setSystemAlertsEnabled(enabled: Boolean) = prefs.setSystemAlertsEnabled(enabled)

    fun setLargeBillThreshold(amount: Double) {
        prefs.setLargeBillThreshold(amount)
        val cur = settings.value.currency.ifBlank { "TZS" }
        emitNotice(
            tr(
                language.value,
                "Kiwango cha Onyo la Bili Kubwa kimewekwa: ${FormatUtils.formatMoney(prefs.largeBillThreshold.value, cur)}",
                "Large Bill Warning threshold set to: ${FormatUtils.formatMoney(prefs.largeBillThreshold.value, cur)}"
            )
        )
    }

    fun sendTestLargeBillWarning() {
        val threshold = prefs.largeBillThreshold.value
        triggerLargeBillWarning(
            billName = tr(language.value, "Bili ya Mfano (Kodi / Umeme)", "Sample Large Bill (Rent / Power)"),
            amount = threshold * 1.25,
            category = tr(language.value, "Bili ya Nyumbani", "Household Bill"),
            forceForTest = true
        )
    }

    fun sendTestSystemNotification() {
        refreshPhonePermissions()
        val ok = notificationManager.sendTestNotification(
            language = language.value,
            businessName = settings.value.businessName.ifBlank { "Mengidata" }
        )
        if (ok) {
            emitNotice(
                tr(
                    language.value,
                    "Taarifa ya majaribio imetumwa kwenye simu yako!",
                    "Test notification sent to your phone!"
                )
            )
        } else {
            emitNotice(
                tr(
                    language.value,
                    "Washa ruhusa ya Taarifa za Simu (POST_NOTIFICATIONS) kwanza.",
                    "Please grant POST_NOTIFICATIONS permission first."
                )
            )
        }
    }

    fun savePendingTransaction(item: PendingTransactionEntity) {
        launchSafe {
            val saved = repository.savePendingTransaction(item)
            refreshStorageStatus()
            val cur = settings.value.currency.ifBlank { "TZS" }
            val lang = language.value
            EveningReminderScheduler.scheduleDailyEveningReminder(getApplication())
            notificationManager.notifyPendingTransactionSaved(
                item = saved,
                currency = cur,
                language = lang
            )
            if (saved.effectivePaidAmount > 0.005) {
                val paidStr = FormatUtils.formatMoney(saved.effectivePaidAmount, cur)
                val msg = if (saved.isFullyPaid) {
                    tr(
                        lang,
                        "Malipo kamili ($paidStr) yametambuliwa na kuingizwa kiotomatiki kwenye mfumo mzima!",
                        "Full payment ($paidStr) automatically recognized and synced across the system!"
                    )
                } else {
                    val leftStr = FormatUtils.formatMoney(saved.remainingAmount, cur)
                    tr(
                        lang,
                        "Kiasi cha $paidStr kimetambuliwa na kuingizwa kiotomatiki kwenye mfumo! Bado $leftStr.",
                        "Partial amount ($paidStr) automatically synced to system! Remaining $leftStr."
                    )
                }
                emitNotice(msg)
            } else {
                emitNotice(
                    tr(
                        lang,
                        "Muamala unaosubiri umehifadhiwa.",
                        "Pending transaction saved."
                    )
                )
            }
        }
    }

    fun recordPendingPayment(id: String, addedAmount: Double, markFull: Boolean = false) {
        launchSafe {
            val existingBefore = pendingTransactions.value.firstOrNull { it.id == id }
            val updated = repository.recordPendingPayment(id, addedAmount, markFull) ?: return@launchSafe
            refreshStorageStatus()
            val cur = settings.value.currency.ifBlank { "TZS" }
            val lang = language.value
            val paidNow = if (markFull) {
                (updated.effectivePaidAmount - (existingBefore?.effectivePaidAmount ?: 0.0)).coerceAtLeast(0.0)
            } else {
                addedAmount.coerceAtLeast(0.0)
            }
            if (!updated.isIncome && paidNow >= prefs.largeBillThreshold.value) {
                triggerLargeBillWarning(
                    billName = updated.description,
                    amount = paidNow,
                    category = updated.category
                )
            }
            EveningReminderScheduler.scheduleDailyEveningReminder(getApplication())
            notificationManager.notifyPendingTransactionSaved(
                item = updated,
                currency = cur,
                language = lang
            )
            val totalPaidStr = FormatUtils.formatMoney(updated.effectivePaidAmount, cur)
            val msg = if (updated.isFullyPaid) {
                tr(
                    lang,
                    "Malipo yamekamilika ($totalPaidStr) na yamesawazishwa kiotomatiki kwenye mfumo mzima!",
                    "Paid in full ($totalPaidStr) and automatically synced across the system!"
                )
            } else {
                val leftStr = FormatUtils.formatMoney(updated.remainingAmount, cur)
                tr(
                    lang,
                    "Kiasi cha ${FormatUtils.formatMoney(paidNow, cur)} kimetambuliwa na mfumo (Jumla: $totalPaidStr • Bado: $leftStr).",
                    "Payment of ${FormatUtils.formatMoney(paidNow, cur)} auto-synced to system (Total: $totalPaidStr • Left: $leftStr)."
                )
            }
            emitNotice(msg)
        }
    }

    fun completePendingTransaction(id: String) {
        launchSafe {
            val posted = repository.completePendingTransaction(id)
            if (posted != null) {
                if (prefs.notificationsEnabled.value && prefs.transactionAlertsEnabled.value) {
                    notificationManager.notifyTransactionSaved(
                        txn = posted,
                        currency = settings.value.currency.ifBlank { "TZS" },
                        language = language.value
                    )
                }
                emitNotice(
                    tr(
                        language.value,
                        "Muamala umekamilika na kuingizwa kwenye Ledger.",
                        "Pending transaction completed and posted to Ledger."
                    )
                )
            }
        }
    }

    fun deletePendingTransaction(id: String) {
        launchSafe {
            if (repository.deletePendingTransaction(id)) {
                emitNotice(
                    tr(
                        language.value,
                        "Muamala unaosubiri umeondolewa.",
                        "Pending transaction removed."
                    )
                )
            }
        }
    }

    fun sendEveningRemindersNow() {
        refreshPhonePermissions()
        EveningReminderScheduler.scheduleDailyEveningReminder(getApplication())
        val cur = settings.value.currency.ifBlank { "TZS" }
        val lang = language.value
        val pendingCount = notificationManager.notifyPendingTransactionsReminder(
            pendingItems = pendingTransactions.value,
            currency = cur,
            language = lang
        )
        val unpaidBillsCount = notificationManager.notifyUnpaidBillsEveningReminder(
            bills = bills.value,
            currency = cur,
            language = lang
        )
        if (pendingCount > 0 || unpaidBillsCount > 0) {
            emitNotice(
                tr(
                    lang,
                    "Ukumbusho umetumwa ($pendingCount miamala inayosubiri · $unpaidBillsCount bili hazijalipwa). Pia utatuma kila siku saa 1:00 jioni.",
                    "Reminder sent ($pendingCount pending transactions · $unpaidBillsCount unpaid bills). Daily 7:00 PM alert active."
                )
            )
        } else {
            emitNotice(
                tr(
                    lang,
                    "Hakuna muamala unaosubiri wala bili isiyolipwa kwa sasa.",
                    "No pending transactions or unpaid bills right now."
                )
            )
        }
    }

    fun runDueBillsAndInvoicesReminderNow() {
        refreshPhonePermissions()
        EveningReminderScheduler.scheduleDailyEveningReminder(getApplication())
        val cur = settings.value.currency.ifBlank { "TZS" }
        val lang = language.value
        val dueCount = notificationManager.runSmartDueReminders(
            bills = bills.value,
            invoices = invoices.value,
            currency = cur,
            language = lang
        )
        val unpaidBillsCount = notificationManager.notifyUnpaidBillsEveningReminder(
            bills = bills.value,
            currency = cur,
            language = lang
        )
        val pendingCount = notificationManager.notifyPendingTransactionsReminder(
            pendingItems = pendingTransactions.value,
            currency = cur,
            language = lang
        )
        val totalSent = dueCount + unpaidBillsCount + pendingCount
        if (totalSent > 0) {
            emitNotice(
                tr(
                    lang,
                    "Ukumbusho wa malipo, bili hazijalipwa na miamala inayosubiri umetumwa.",
                    "Reminders for unpaid bills, due items, and pending transactions sent."
                )
            )
        } else {
            emitNotice(
                tr(
                    lang,
                    "Hakuna bili isiyolipwa wala muamala unaosubiri leo.",
                    "No unpaid bills or pending transactions right now."
                )
            )
        }
    }

    fun openInstallPermissionSettings(): Intent = updateManager.buildInstallPermissionIntent()

    fun openManageStorageSettings(): Intent = notificationManager.buildManageStoragePermissionIntent()

    fun openManageStorageFallbackSettings(): Intent = notificationManager.buildManageAllFilesFallbackIntent()

    fun openAppNotificationSettings(): Intent = notificationManager.buildAppNotificationSettingsIntent()

    fun openAppDetailsSettings(): Intent = notificationManager.buildAppDetailsSettingsIntent()

    fun openReleasesInBrowser(): Intent = updateManager.buildReleasesBrowserIntent()

    fun notifyFileSaved() {
        emitNotice(tr(language.value, "Faili limehifadhiwa.", "File saved."))
    }

    fun notifyPdfSaved(onOpenPdf: () -> Unit) {
        emitNotice(
            message = tr(
                language.value,
                "PDF imehifadhiwa kikamilifu! Gusa kufungua.",
                "PDF saved successfully! Tap to open."
            ),
            undoLabel = tr(language.value, "Fungua PDF", "Open PDF"),
            onUndo = onOpenPdf
        )
    }

    fun notifyNoPdfViewer() {
        emitNotice(
            tr(
                language.value,
                "Hakuna programu ya kufungua PDF kwenye simu hii — unaweza kutuma au kuchapisha.",
                "No PDF viewer app found — you can share or print instead."
            )
        )
    }

    fun notifyExcelSaved(onOpenExcel: () -> Unit) {
        emitNotice(
            message = tr(
                language.value,
                "Ripoti ya Excel (.xlsx) imehifadhiwa! Gusa kufungua.",
                "Excel report (.xlsx) saved! Tap to open."
            ),
            undoLabel = tr(language.value, "Fungua Excel", "Open Excel"),
            onUndo = onOpenExcel
        )
    }

    fun notifyNoExcelViewer() {
        emitNotice(
            tr(
                language.value,
                "Hakuna Excel/Google Sheets kwenye kifaa hiki — tumia 'Tuma Excel' au tazama hapa ndani.",
                "No Excel/Sheets app installed — view tabs inside the app or tap Share Excel."
            )
        )
    }

    fun setPerformanceMode(mode: PerformanceModePreference) {
        if (prefs.performanceMode.value == mode) return
        prefs.setPerformanceMode(mode)
        refreshDevicePerformance(includeDbProbe = true)
        val lang = language.value
        emitNotice(
            tr(
                lang,
                "Hali ya utendaji imewekwa: ${mode.label(lang)}",
                "Performance mode set to: ${mode.label(lang)}"
            )
        )
    }

    fun onAndroidSystemPerformanceSignal() {
        val now = System.currentTimeMillis()
        if (now - lastAndroidPerfSignalMs < 350L) return
        lastAndroidPerfSignalMs = now
        refreshDevicePerformance(includeDbProbe = false)
    }

    fun updateLiveFrameMetrics(fps: Int, droppedPercent: Int) {
        val current = _deviceTelemetry.value
        if (current.liveFps == fps && current.droppedFramePercent == droppedPercent) return
        _deviceTelemetry.value = current.copy(
            liveFps = fps,
            droppedFramePercent = droppedPercent,
            refreshRateHz = if (activeWindowRefreshHz > 0) activeWindowRefreshHz else current.refreshRateHz
        )
    }

    fun onWindowRefreshRateApplied(appliedHz: Int) {
        activeWindowRefreshHz = appliedHz
        val current = _deviceTelemetry.value
        if (current.refreshRateHz != appliedHz) {
            _deviceTelemetry.value = current.copy(refreshRateHz = appliedHz)
        }
    }

    fun refreshDevicePerformance(includeDbProbe: Boolean = false) {
        launchSafe {
            val prev = _deviceTelemetry.value
            val freshHw = withContext(Dispatchers.Default) {
                DevicePerformanceEngine.captureHardwareSnapshot(
                    context = getApplication(),
                    memoryPressureActive = false,
                    liveFps = prev.liveFps,
                    droppedFramePercent = prev.droppedFramePercent,
                    dbQueryLatencyMs = prev.dbQueryLatencyMs,
                    totalDbRows = prev.totalDbRows
                )
            }
            val (latencyMs, totalRows) = if (includeDbProbe) {
                withContext(Dispatchers.IO) {
                    database.probeQueryLatency()
                }
            } else {
                prev.dbQueryLatencyMs to prev.totalDbRows
            }
            _deviceTelemetry.value = freshHw.copy(
                dbQueryLatencyMs = latencyMs,
                totalDbRows = totalRows
            )
        }
    }

    fun refreshSystemHealth(repairedCount: Int = _systemHealth.value.ledgerAutoRepairedCount) {
        launchSafe(Dispatchers.IO) {
            computeAndUpdateSystemHealthLocked(repairedCount = repairedCount)
        }
    }

    private suspend fun computeAndUpdateSystemHealthLocked(
        repairedCount: Int = _systemHealth.value.ledgerAutoRepairedCount
    ) {
        val app = getApplication<Application>()
        val dbDiag = runCatching { database.readDiagnostics() }
            .getOrDefault(MengiDatabase.DatabaseDiagnostics())
        val storage = runCatching { repository.refreshStorageStatusAsync() }
            .getOrDefault(phoneStorageStatus.value)
        val backupLayers = listOf(
            storage.hasInternalBackup,
            storage.hasPhoneStorageBackup,
            storage.hasPublicDocumentsBackup,
            storage.hasDownloadMirrorBackup,
            storage.hasCustomFolderBackup
        ).count { it }
        val hasCrash = SystemStabilityEngine.hasPreviousCrashReport(app)
        val usedRam = _deviceTelemetry.value.usedRamPercent
        _systemHealth.value = SystemStabilityEngine.computeSystemHealth(
            dbIntegrityOk = dbDiag.integrityOk,
            walModeActive = dbDiag.walModeActive,
            dbSizeKb = dbDiag.sizeKb,
            activeBackupLayers = backupLayers,
            androidSystemBackupArmed = storage.androidSystemBackupArmed,
            hasPreviousCrashReport = hasCrash,
            usedRamPercent = usedRam,
            ledgerAutoRepairedCount = repairedCount
        )
    }

    fun onSystemMemoryPressure(level: Int) {
        launchSafe(Dispatchers.IO) {
            DevicePerformanceEngine.clearSafeTempCaches(getApplication())
            val prev = _deviceTelemetry.value
            val ecoProfile = DevicePerformanceEngine.resolveProfile(
                prev.copy(memoryPressureActive = true),
                PerformanceModePreference.ECO
            )
            val tuned = database.optimizeAndShrinkMemory(
                cacheKb = ecoProfile.sqliteCacheKb,
                mmapBytes = ecoProfile.sqliteMmapBytes,
                tempInMemory = ecoProfile.sqliteTempInMemory
            )
            lastAppliedSqlTierKey = ecoProfile.resolvedTier.name
            _deviceTelemetry.value = DevicePerformanceEngine.captureHardwareSnapshot(
                context = getApplication(),
                memoryPressureActive = level > 0,
                liveFps = prev.liveFps,
                droppedFramePercent = prev.droppedFramePercent,
                dbQueryLatencyMs = tuned.queryLatencyMs,
                totalDbRows = tuned.totalRows
            )
        }
    }

    fun optimizeSystemNow() {
        if (_isOptimizingPerformance.value) return
        launchSafe {
            maintenanceMutex.withLock {
                _isOptimizingPerformance.value = true
                try {
                    val prev = _deviceTelemetry.value
                    val heapBeforeMb = prev.appUsedHeapMb

                    val updateInProgress = when (_updateState.value) {
                        is UpdateUiState.Downloading,
                        is UpdateUiState.Verifying,
                        is UpdateUiState.ReadyToInstall,
                        is UpdateUiState.Installing -> true
                        else -> false
                    }

                    // Stage 1: Clear temporary app caches safely (protect active OTA updates & database)
                    val freedBytes = withContext(Dispatchers.IO) {
                        DevicePerformanceEngine.clearSafeTempCaches(
                            context = getApplication(),
                            preserveUpdateApks = updateInProgress
                        )
                    }

                    // Stage 2: Full ledger & savings integrity check + cross-month recovery
                    val repairedRecords = withContext(Dispatchers.IO) {
                        runCatching { repository.reconcileLedgerIntegrity(skipCategorySeed = true) }.getOrDefault(0)
                    }

                    val preSnapshot = withContext(Dispatchers.Default) {
                        DevicePerformanceEngine.captureHardwareSnapshot(
                            context = getApplication(),
                            memoryPressureActive = false,
                            liveFps = prev.liveFps,
                            droppedFramePercent = prev.droppedFramePercent
                        )
                    }
                    val resolved = DevicePerformanceEngine.resolveProfile(preSnapshot, performanceMode.value)

                    // Stage 3: SQLite quick integrity verification, WAL checkpoint & cache tuning
                    val (dbIntegrityOk, dbResult) = withContext(Dispatchers.IO) {
                        val integrityOk = database.verifyQuickIntegrity()
                        if (integrityOk) {
                            SystemStabilityEngine.clearLastCrashReport(getApplication())
                        }
                        val tuned = database.optimizeAndShrinkMemory(
                            cacheKb = resolved.sqliteCacheKb,
                            mmapBytes = resolved.sqliteMmapBytes,
                            tempInMemory = resolved.sqliteTempInMemory
                        )
                        integrityOk to tuned
                    }
                    lastAppliedSqlTierKey = "${resolved.resolvedTier.name}_${resolved.sqliteCacheKb}_${resolved.sqliteMmapBytes}_${resolved.sqliteTempInMemory}"

                    // Stage 4: Safe Phone Storage auto-backup verification (never overwrite real data with demo)
                    val backupSynced = withContext(Dispatchers.IO) {
                        val canSafeSync = autoPhoneBackupEnabled.value &&
                            !(repository.isDatabaseOnlyDemoOrEmpty() && repository.hasExistingRealPublicBackup())
                        if (canSafeSync) {
                            runCatching { repository.syncToPhoneStorageNow() }.getOrDefault(false)
                        } else {
                            false
                        }
                    }
                    if (backupSynced) {
                        refreshStorageStatus()
                    }

                    // Stage 5: Reclaim unreachable heap & refresh live telemetry + system health
                    withContext(Dispatchers.Default) {
                        System.gc()
                    }

                    val freshHw = withContext(Dispatchers.Default) {
                        DevicePerformanceEngine.captureHardwareSnapshot(
                            context = getApplication(),
                            memoryPressureActive = false,
                            liveFps = prev.liveFps,
                            droppedFramePercent = prev.droppedFramePercent,
                            dbQueryLatencyMs = dbResult.queryLatencyMs,
                            totalDbRows = dbResult.totalRows
                        )
                    }
                    _deviceTelemetry.value = freshHw.copy(
                        refreshRateHz = activeWindowRefreshHz.coerceAtLeast(freshHw.refreshRateHz)
                    )
                    withContext(Dispatchers.IO) {
                        computeAndUpdateSystemHealthLocked(repairedCount = repairedRecords)
                    }

                    val reclaimedHeapMb = (heapBeforeMb - freshHw.appUsedHeapMb).coerceAtLeast(0)
                    val report = OptimizationReport(
                        freedCacheBytes = freedBytes,
                        reclaimedHeapMb = reclaimedHeapMb,
                        dbLatencyMs = dbResult.queryLatencyMs,
                        dbIntegrityOk = dbIntegrityOk,
                        walCheckpointed = dbResult.walCheckpointed,
                        appliedRefreshHz = activeWindowRefreshHz.coerceAtLeast(resolved.targetRefreshRateHz),
                        appliedDbCacheMb = dbResult.cacheMb,
                        appliedDbMmapMb = dbResult.mmapMb,
                        repairedRecordsCount = repairedRecords,
                        backupSynced = backupSynced,
                        resolvedTier = resolved.resolvedTier,
                        completedAtMillis = System.currentTimeMillis()
                    )
                    _lastOptimizationReport.value = report

                    val freedKb = (freedBytes / 1024L).coerceAtLeast(0L)
                    val freedLabel = if (freedKb >= 1024L) {
                        String.format(java.util.Locale.US, "%.1f MB", freedKb / 1024.0)
                    } else {
                        "$freedKb KB"
                    }
                    val latencyLabel = String.format(java.util.Locale.US, "%.1f ms", dbResult.queryLatencyMs)
                    val repairPart = if (repairedRecords > 0) {
                        tr(language.value, " · Rekodi $repairedRecords zimesawazishwa", " · $repairedRecords records repaired")
                    } else {
                        tr(language.value, " · Salio & Akiba OK", " · Ledger & Savings OK")
                    }
                    val backupPart = if (backupSynced) {
                        tr(language.value, " · Backup OK", " · Backup OK")
                    } else ""
                    val dbStatusLabel = if (dbIntegrityOk) "DB $latencyLabel" else tr(language.value, "DB Kagua ($latencyLabel)", "DB Check ($latencyLabel)")
                    emitNotice(
                        tr(
                            language.value,
                            "Mfumo umeboreshwa · $dbStatusLabel · Cache $freedLabel$repairPart$backupPart",
                            "System upgraded & tuned · $dbStatusLabel · Cache $freedLabel$repairPart$backupPart"
                        )
                    )
                } finally {
                    _isOptimizingPerformance.value = false
                }
            }
        }
    }

    fun setAntiScreenCopyEnabled(enabled: Boolean) {
        prefs.setAntiScreenCopyEnabled(enabled)
        emitNotice(
            if (enabled) {
                tr(
                    language.value,
                    "Ulinzi wa kunakili skrini (Anti-Screenshot) umewashwa.",
                    "Anti-Screenshot & Screen Recording guard enabled."
                )
            } else {
                tr(
                    language.value,
                    "Ulinzi wa kunakili skrini umezimwa.",
                    "Anti-Screenshot guard disabled."
                )
            }
        )
    }

    fun refreshCopyrightIntegrity() {
        launchSafe(Dispatchers.IO) {
            _copyrightIntegrity.value = runCatching {
                CopyrightVault.verifyIntegrity(getApplication())
            }.getOrDefault(CopyrightIntegrityReport())
        }
    }

    fun notifyFileError() {
        emitNotice(tr(language.value, "Imeshindwa kuhifadhi faili.", "Failed to save file."))
    }

    fun notifySafPickerUnavailable(savedToDocuments: Boolean = false, filename: String = "") {
        emitNotice(
            if (savedToDocuments && filename.isNotBlank()) {
                tr(
                    language.value,
                    "Kiteuzi cha faili hakipatikani — $filename imehifadhiwa kwenye Documents/Mengidata.",
                    "System file picker unavailable — $filename saved to Documents/Mengidata."
                )
            } else {
                tr(
                    language.value,
                    "Kiteuzi cha kuhifadhi faili hakipatikani kwenye kifaa hiki.",
                    "System file picker is unavailable on this device."
                )
            }
        )
    }

    private fun showToastSafe(message: String) {
        val showBlock = {
            runCatching {
                Toast.makeText(getApplication(), message, Toast.LENGTH_LONG).show()
            }
            Unit
        }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            showBlock()
        } else {
            mainHandler.post(showBlock)
        }
    }

    private fun emitNotice(message: String, undoLabel: String? = null, onUndo: (() -> Unit)? = null) {
        _notices.tryEmit(SnackbarNotice(message, undoLabel, onUndo))
    }
}
