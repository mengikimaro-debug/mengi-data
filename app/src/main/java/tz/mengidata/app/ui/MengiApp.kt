package tz.mengidata.app.ui

import android.Manifest
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Copyright
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.launch
import tz.mengidata.app.R
import tz.mengidata.app.backup.AndroidSystemBackupScheduler
import tz.mengidata.app.data.accounting.AutoAccountingEngine
import tz.mengidata.app.i18n.AppLanguage
import tz.mengidata.app.i18n.FormatUtils
import tz.mengidata.app.i18n.tr
import tz.mengidata.app.security.UninstallAuthActivity
import tz.mengidata.app.ui.components.AboutAppSheet
import tz.mengidata.app.ui.components.AutoAccountingSheet
import tz.mengidata.app.ui.components.BusinessHealthDiagnosticsSheet
import tz.mengidata.app.ui.components.ExcelReportPreviewDialog
import tz.mengidata.app.ui.components.GlobalSearchSheet
import tz.mengidata.app.ui.components.MengiMotion
import tz.mengidata.app.ui.components.MengiSidebarSheet
import tz.mengidata.app.ui.components.OneUiFloatingNavBar
import tz.mengidata.app.ui.components.OneUiNavTab
import tz.mengidata.app.ui.components.PartyDirectorySheet
import tz.mengidata.app.ui.components.PinLockScreen
import tz.mengidata.app.ui.components.RecoveryVaultSheet
import tz.mengidata.app.ui.components.ScanAccountAlertSheet
import tz.mengidata.app.ui.components.StatementPdfPreviewDialog
import tz.mengidata.app.ui.components.UpdateScreen
import tz.mengidata.app.ui.navigation.BillsRoute
import tz.mengidata.app.ui.navigation.DashboardRoute
import tz.mengidata.app.ui.navigation.HubRoute
import tz.mengidata.app.ui.navigation.InvoicesRoute
import tz.mengidata.app.ui.navigation.NetworkFeesRoute
import tz.mengidata.app.ui.navigation.SettingsRoute
import tz.mengidata.app.ui.navigation.TransactionsRoute
import tz.mengidata.app.ui.navigation.UpdateRoute
import tz.mengidata.app.ui.navigation.WalletRoute
import tz.mengidata.app.ui.screens.BillsScreen
import tz.mengidata.app.ui.screens.DashboardScreen
import tz.mengidata.app.ui.screens.HubScreen
import tz.mengidata.app.ui.screens.InvoicesScreen
import tz.mengidata.app.ui.screens.NetworkFeesScreen
import tz.mengidata.app.ui.screens.SettingsScreen
import tz.mengidata.app.ui.screens.TransactionsScreen
import tz.mengidata.app.ui.screens.WalletScreen
import tz.mengidata.app.security.AppBiometricAuthenticator
import tz.mengidata.app.security.AppBiometricStatus
import tz.mengidata.app.security.BiometricAuthOutcome
import tz.mengidata.app.security.BiometricAvailability
import tz.mengidata.app.security.CopyrightIntegrityReport
import tz.mengidata.app.security.CopyrightVault
import tz.mengidata.app.security.UninstallGuardSession
import tz.mengidata.app.security.UninstallProtectionManager
import tz.mengidata.app.data.accounting.SpendingAlertSeverity
import tz.mengidata.app.system.LocalDevicePerformance
import tz.mengidata.app.ui.components.BusinessProfileSheet
import tz.mengidata.app.ui.components.LuxuryAmbientCanvasBackdrop
import tz.mengidata.app.ui.components.PulsingStatusDot
import tz.mengidata.app.ui.components.luxuryPressScale
import tz.mengidata.app.ui.components.luxurySpecularTopEdge
import tz.mengidata.app.ui.theme.LocalMengiColors
import tz.mengidata.app.ui.theme.MengidataTheme
import tz.mengidata.app.viewmodel.MengiViewModel
import tz.mengidata.app.viewmodel.PendingFileExport

private data class TopLevelDestination(
    val route: Any,
    val labelSw: String,
    val labelEn: String,
    val icon: ImageVector,
    val tag: String
)

private val PrimaryDestinations = listOf(
    TopLevelDestination(DashboardRoute, "Dashibodi", "Home", Icons.Rounded.Home, "nav_dashboard"),
    TopLevelDestination(WalletRoute, "Wallet", "Wallet", Icons.Rounded.AccountBalanceWallet, "nav_wallet"),
    TopLevelDestination(TransactionsRoute, "Miamala", "Ledger", Icons.Rounded.SwapHoriz, "nav_transactions"),
    TopLevelDestination(BillsRoute, "Bili", "Bills", Icons.AutoMirrored.Rounded.ReceiptLong, "nav_bills")
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MengiApp(viewModel: MengiViewModel) {
    val context = LocalContext.current
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val dynamicColorEnabled by viewModel.dynamicColorEnabled.collectAsStateWithLifecycle()
    val highContrastEnabled by viewModel.highContrastEnabled.collectAsStateWithLifecycle()
    val language by viewModel.language.collectAsStateWithLifecycle()
    val privacyMaskEnabled by viewModel.privacyMaskEnabled.collectAsStateWithLifecycle()
    val antiScreenCopyEnabled by viewModel.antiScreenCopyEnabled.collectAsStateWithLifecycle()
    val pinLockEnabled by viewModel.pinLockEnabled.collectAsStateWithLifecycle()
    val biometricLockEnabled by viewModel.biometricLockEnabled.collectAsStateWithLifecycle()
    val appBiometricStatus by viewModel.appBiometricStatus.collectAsStateWithLifecycle()
    val copyrightIntegrity by viewModel.copyrightIntegrity.collectAsStateWithLifecycle()
    val isAppUnlocked by viewModel.isAppUnlocked.collectAsStateWithLifecycle()
    var biometricLockError by remember(isAppUnlocked, biometricLockEnabled) { mutableStateOf<String?>(null) }
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val spendingAlert by viewModel.spendingAlertState.collectAsStateWithLifecycle()
    val devicePerformance by viewModel.devicePerformance.collectAsStateWithLifecycle()
    val statementPdfPreview by viewModel.statementPdfPreview.collectAsStateWithLifecycle()
    val excelReportPreview by viewModel.excelReportPreview.collectAsStateWithLifecycle()

    val navController = rememberNavController()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var pendingExport by remember { mutableStateOf<PendingFileExport?>(null) }
    var quickAddTxnTrigger by remember { mutableIntStateOf(0) }
    var requestedTxnTab by remember { mutableStateOf("list") }
    var requestedPendingFilter by remember { mutableStateOf("all") }
    var requestedTxnTabTrigger by remember { mutableIntStateOf(0) }
    var showGlobalSearch by remember { mutableStateOf(false) }
    var showBusinessHealthAdvisor by remember { mutableStateOf(false) }
    var showAutoAccountingSheet by remember { mutableStateOf(false) }
    var showPartyDirectory by remember { mutableStateOf(false) }
    var showGlobalRecoveryVault by remember { mutableStateOf(false) }
    var showAboutApp by remember { mutableStateOf(false) }
    var showBusinessProfileSheet by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        viewModel.refreshPhonePermissions()
    }

    val legacyWriteStoragePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        viewModel.refreshPhonePermissions()
        viewModel.refreshStorageStatus()
        viewModel.refreshSavedPublicPdfs()
    }

    val deviceAdminActivationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { _ ->
        UninstallGuardSession.revokeTemporaryUnlock()
        viewModel.refreshUninstallProtectionStatus()
        if (UninstallProtectionManager.isDeviceAdminActive(context)) {
            viewModel.markUninstallProtectionArmed()
            val needsAccessibility = !UninstallProtectionManager.isAccessibilityGuardEnabled(context)
            viewModel.emitSecurityNotice(
                if (needsAccessibility) {
                    tr(
                        language,
                        "Hatua 1 imekamilika! Sasa washa Hatua 2 (Accessibility) ili Android idai Fingerprint wakati wa Uninstall.",
                        "Step 1 active! Now enable Step 2 (Accessibility) so Android demands Fingerprint on Uninstall."
                    )
                } else {
                    tr(
                        language,
                        "Ulinzi kamili wa Android System Fingerprint umewashwa!",
                        "Full Android System Fingerprint Uninstall Guard is active!"
                    )
                }
            )
        } else {
            viewModel.emitSecurityNotice(
                tr(
                    language,
                    "Device Admin haikuwashwa. Bonyeza 'Activate' kwenye dirisha la Android ili kuzuia kuondoa app.",
                    "Device Admin was not activated. Tap Activate on the Android prompt."
                )
            )
        }
    }

    val openEnrollFingerprintSettings: () -> Unit = {
        viewModel.suppressAutoLockTemporarily(45_000L)
        UninstallGuardSession.grantTemporaryUnlock(30_000L)
        val openedEnroll = runCatching {
            context.startActivity(UninstallProtectionManager.buildEnrollFingerprintIntent())
        }.isSuccess
        if (!openedEnroll) {
            runCatching {
                context.startActivity(UninstallProtectionManager.buildSecuritySettingsFallbackIntent())
            }
        }
    }

    val openBiometricEnrollSettings: () -> Unit = {
        viewModel.suppressAutoLockTemporarily(45_000L)
        UninstallGuardSession.grantTemporaryUnlock(30_000L)
        val openedEnroll = runCatching {
            context.startActivity(AppBiometricAuthenticator.buildEnrollBiometricIntent())
        }.isSuccess
        if (!openedEnroll) {
            runCatching {
                context.startActivity(AppBiometricAuthenticator.buildSecuritySettingsFallbackIntent())
            }
        }
    }

    val requestUnlockWithBiometrics: () -> Unit = {
        viewModel.suppressAutoLockTemporarily(15_000L)
        biometricLockError = null
        AppBiometricAuthenticator.authenticateAppAccess(
            context = context,
            language = language,
            title = settings.businessName.ifBlank { "VaultLedger" },
            subtitle = tr(language, "Fungua Kufuri ya Faragha ya Fedha", "Unlock Financial Privacy Vault"),
            description = tr(
                language,
                "Thibitisha utambulisho wako kwa Biometric ili kufikia taarifa za biashara na salio.",
                "Verify your biometrics to access your private business ledger and balances."
            ),
            hasAppPinFallback = pinLockEnabled,
            allowDeviceCredentialFallback = true,
            confirmationRequired = false
        ) { outcome ->
            when (outcome) {
                is BiometricAuthOutcome.Success -> {
                    biometricLockError = null
                    viewModel.unlockWithBiometricSuccess()
                }
                is BiometricAuthOutcome.UseAppPinFallback -> {
                    biometricLockError = tr(language, "Ingiza namba yako ya siri (PIN).", "Enter your 4-digit PIN.")
                }
                is BiometricAuthOutcome.Cancelled -> {
                    biometricLockError = tr(
                        language,
                        "Uthibitisho umeghairiwa. Gusa tena kufungua.",
                        "Authentication cancelled. Tap below to try again."
                    )
                }
                is BiometricAuthOutcome.Unavailable -> {
                    biometricLockError = tr(
                        language,
                        "Hakuna alama ya kidole au kifuli kilichosajiliwa kwenye kifaa.",
                        "No device biometrics or screen lock enrolled."
                    )
                }
                is BiometricAuthOutcome.Error -> {
                    biometricLockError = outcome.message
                }
            }
        }
    }

    val handleToggleBiometricLock: (Boolean) -> Unit = { enable ->
        val status = AppBiometricAuthenticator.getStatus(context)
        viewModel.refreshAppBiometricStatus()
        if (enable && (status == AppBiometricStatus.NONE_ENROLLED || status == AppBiometricStatus.UNAVAILABLE)) {
            viewModel.emitSecurityNotice(
                if (status == AppBiometricStatus.NONE_ENROLLED) {
                    tr(
                        language,
                        "Sajili alama ya kidole au kifuli cha simu kwanza kwenye mipangilio ya Android.",
                        "Please enroll fingerprint, face, or screen lock in Android Settings first."
                    )
                } else {
                    tr(
                        language,
                        "Kifaa hiki hakina kihisi cha Biometric au kifuli kinachopatikana.",
                        "No biometric sensor or credential lock is available on this device."
                    )
                }
            )
            if (status == AppBiometricStatus.NONE_ENROLLED) {
                openBiometricEnrollSettings()
            }
        } else {
            viewModel.suppressAutoLockTemporarily(15_000L)
            AppBiometricAuthenticator.authenticateAppAccess(
                context = context,
                language = language,
                title = if (enable) {
                    tr(language, "Washa Ulinzi wa Biometric", "Enable Biometric App Lock")
                } else {
                    tr(language, "Zima Ulinzi wa Biometric", "Disable Biometric App Lock")
                },
                subtitle = tr(language, "Thibitisha Utambulisho Wako", "Verify Your Identity"),
                description = if (enable) {
                    tr(
                        language,
                        "Thibitisha kwa alama ya kidole, uso, au kifuli ili kufunga ufikiaji wa programu.",
                        "Authenticate with biometrics or device lock to protect app access."
                    )
                } else {
                    tr(
                        language,
                        "Thibitisha utambulisho wako ili kuzima ulinzi wa Biometric.",
                        "Authenticate to turn off Biometric App Lock."
                    )
                },
                hasAppPinFallback = false,
                allowDeviceCredentialFallback = true,
                confirmationRequired = true
            ) { outcome ->
                when (outcome) {
                    is BiometricAuthOutcome.Success -> {
                        viewModel.setBiometricLockEnabled(enable)
                    }
                    is BiometricAuthOutcome.Unavailable -> {
                        viewModel.emitSecurityNotice(
                            tr(
                                language,
                                "Uthibitisho wa Biometric haupatikani kwenye kifaa hiki.",
                                "Biometric authentication is unavailable on this device."
                            )
                        )
                    }
                    is BiometricAuthOutcome.Error -> {
                        viewModel.emitSecurityNotice(outcome.message)
                    }
                    BiometricAuthOutcome.Cancelled,
                    BiometricAuthOutcome.UseAppPinFallback -> Unit
                }
            }
        }
    }

    val handleActivateDeviceAdmin: () -> Unit = {
        val biometricStatus = UninstallProtectionManager.getBiometricStatus(context)
        if (biometricStatus == BiometricAvailability.NONE_ENROLLED) {
            viewModel.emitSecurityNotice(
                tr(
                    language,
                    "Sajili Alama ya Kidole kwanza kwenye mipangilio ya Android.",
                    "Please enroll a Fingerprint in Android Settings first."
                )
            )
            openEnrollFingerprintSettings()
        } else if (UninstallProtectionManager.isDeviceOwner(context)) {
            UninstallProtectionManager.authenticateFingerprint(
                context = context,
                title = tr(language, "Washa Ulinzi wa Device Owner", "Enable Device Owner Lock"),
                subtitle = tr(language, "Thibitisha Alama ya Kidole", "Verify Fingerprint"),
                description = tr(
                    language,
                    "Weka kidole chako ili kufunga uondoaji wa app katika mfumo mzima wa Android.",
                    "Scan your Fingerprint to lock uninstallation across Android System."
                ),
                cancelLabel = tr(language, "Ghairi", "Cancel"),
                allowCredentialFallbackIfNoBiometric = true,
                onSuccess = { viewModel.enableDeviceOwnerUninstallBlockAfterFingerprint() },
                onFailure = { }
            )
        } else {
            // Directly open Android's official Device Admin activation prompt after Fingerprint (if available)
            val launchAdminPrompt = {
                UninstallGuardSession.grantTemporaryUnlock(25_000L)
                runCatching {
                    deviceAdminActivationLauncher.launch(
                        UninstallProtectionManager.buildActivateDeviceAdminIntent(context, language)
                    )
                }.onFailure {
                    viewModel.emitSecurityNotice(
                        tr(
                            language,
                            "Imeshindwa kufungua dirisha la Android Device Admin.",
                            "Could not open Android Device Admin activation screen."
                        )
                    )
                }
            }
            if (biometricStatus == BiometricAvailability.READY) {
                UninstallProtectionManager.authenticateFingerprint(
                    context = context,
                    title = tr(language, "Hatua 1 · Android Device Admin", "Step 1 · Android Device Admin"),
                    subtitle = tr(language, "Thibitisha Alama ya Kidole", "Verify Fingerprint"),
                    description = tr(
                        language,
                        "Weka kidole chako kisha bonyeza 'Activate' kwenye dirisha la mfumo wa Android.",
                        "Verify your Fingerprint, then tap Activate on the Android System dialog."
                    ),
                    cancelLabel = tr(language, "Ghairi", "Cancel"),
                    allowCredentialFallbackIfNoBiometric = false,
                    onSuccess = { launchAdminPrompt() },
                    onFailure = { reason ->
                        if (reason != "CANCELLED") {
                            viewModel.emitSecurityNotice(
                                tr(
                                    language,
                                    "Uthibitisho wa Alama ya Kidole umeshindikana.",
                                    "Fingerprint verification failed."
                                )
                            )
                        }
                    }
                )
            } else {
                launchAdminPrompt()
            }
        }
    }

    val handleOpenAccessibilityGuard: () -> Unit = {
        UninstallGuardSession.grantTemporaryUnlock(45_000L)
        viewModel.emitSecurityNotice(
            tr(
                language,
                "Tafuta 'Installed apps' → 'Ulinzi wa Kuondoa VaultLedger (Fingerprint)' kisha WASHA.",
                "Open 'Installed apps' → 'Ulinzi wa Kuondoa VaultLedger (Fingerprint)' and turn it ON."
            )
        )
        runCatching {
            context.startActivity(UninstallProtectionManager.buildOpenAccessibilitySettingsIntent())
        }
    }

    val handleOpenRestrictedSettingsAppInfo: () -> Unit = {
        UninstallGuardSession.grantTemporaryUnlock(45_000L)
        viewModel.emitSecurityNotice(
            tr(
                language,
                "Bonyeza nukta 3 juu kulia (⋮) → 'Allow restricted settings', kisha rudi uwashe Hatua 2.",
                "Tap top-right 3 dots (⋮) → 'Allow restricted settings', then return and enable Step 2."
            )
        )
        runCatching {
            context.startActivity(UninstallProtectionManager.buildOpenAppInfoSettingsIntent(context))
        }
    }

    val handleDisableUninstallProtection: () -> Unit = {
        UninstallProtectionManager.authenticateFingerprint(
            context = context,
            title = tr(language, "Zima Ulinzi wa Kuondoa App", "Unlock Uninstall Guard"),
            subtitle = tr(language, "Alama ya Kidole inahitajika", "Fingerprint Required"),
            description = tr(
                language,
                "Weka kidole chako ili kuzima ulinzi wa Android System wa kuondoa app.",
                "Scan your Fingerprint to unlock Android System uninstall protection."
            ),
            cancelLabel = tr(language, "Ghairi", "Cancel"),
            allowCredentialFallbackIfNoBiometric = true,
            onSuccess = {
                viewModel.deactivateUninstallProtectionAfterFingerprint(
                    notifyUser = true,
                    clearDeviceOwnerForUninstall = false
                )
            },
            onFailure = { reason ->
                if (reason != "CANCELLED") {
                    viewModel.emitSecurityNotice(
                        tr(
                            language,
                            "Alama ya kidole haikuthibitishwa — ulinzi bado umewashwa.",
                            "Fingerprint not verified — uninstall protection remains armed."
                        )
                    )
                }
            }
        )
    }

    val handleFingerprintGuidedUninstall: () -> Unit = {
        val isActive = UninstallProtectionManager.isUninstallProtectionActive(context)
        viewModel.suppressAutoLockTemporarily(60_000L)
        val uninstallIntent = Intent(context, UninstallAuthActivity::class.java).apply {
            putExtra(UninstallAuthActivity.EXTRA_TRIGGER_MODE, UninstallAuthActivity.TRIGGER_UNINSTALL)
            putExtra(UninstallAuthActivity.EXTRA_SKIP_FINGERPRINT, !isActive)
            putExtra(UninstallAuthActivity.EXTRA_FROM_IN_APP, true)
        }
        runCatching { context.startActivity(uninstallIntent) }
    }

    val adbDeviceOwnerCommand = remember(context) {
        UninstallProtectionManager.buildAdbDeviceOwnerCommand(context)
    }

    val handleCopyDeviceOwnerCommand: () -> Unit = {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("ADB Device Owner Command", adbDeviceOwnerCommand))
        viewModel.emitSecurityNotice(
            tr(
                language,
                "Amri ya ADB Device Owner imenakiliwa.",
                "ADB Device Owner command copied to clipboard."
            )
        )
    }

    val handleCopyCopyrightCertificate: () -> Unit = {
        val certText = CopyrightVault.buildCertificateText(copyrightIntegrity, language)
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("VaultLedger Copyright Certificate", certText))
        viewModel.emitSecurityNotice(
            tr(
                language,
                "Hati ya Hatimiliki imenakiliwa kwenye ubao wa kunakili.",
                "Copyright certificate copied to clipboard."
            )
        )
    }

    val requestManageStoragePermission: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val openedPerApp = runCatching {
                context.startActivity(viewModel.openManageStorageSettings())
            }.isSuccess
            if (!openedPerApp) {
                runCatching {
                    context.startActivity(viewModel.openManageStorageFallbackSettings())
                }.onFailure {
                    runCatching { context.startActivity(viewModel.openAppDetailsSettings()) }
                }
            }
        } else {
            runCatching {
                legacyWriteStoragePermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.refreshPhonePermissions()
        viewModel.refreshUninstallProtectionStatus()
        viewModel.onAllMandatorySystemPermissionsReady()
        val needsPostNotifications = withContext(Dispatchers.IO) {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                !viewModel.notificationManager.isPostNotificationsGranted()
        }
        if (needsPostNotifications) {
            runCatching {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    // Launch PackageInstaller confirmation & FileProvider APK install intents directly from the
    // foreground Activity so Android 14/15/16 Background Activity Launch (BAL) never blocks them.
    LaunchedEffect(Unit) {
        viewModel.installLaunchRequests.collect { installIntent ->
            val activity = context as? Activity
            val launched = runCatching {
                if (activity != null) {
                    activity.startActivity(installIntent)
                } else {
                    installIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(installIntent)
                }
            }.isSuccess
            if (!launched) {
                viewModel.fallbackToDirectInstallIfAvailable()
            }
        }
    }

    val createDocumentLauncher = rememberLauncherForActivityResult(
        contract = CreateDocumentWithMimeContract()
    ) { uri: Uri? ->
        val export = pendingExport ?: viewModel.consumePendingExportFallback()
        pendingExport = null
        if (uri != null && export != null) {
            scope.launch {
                val saved = withContext(Dispatchers.IO) {
                    writeBytesToUri(context, uri, export.bytes)
                }
                if (saved) {
                    when {
                        export.mimeType == "application/pdf" -> {
                            viewModel.savePublicPdfMirror(export.filename, export.bytes)
                            viewModel.notifyPdfSaved {
                                openPdfSafely(
                                    context = context,
                                    safUri = uri,
                                    filename = export.filename,
                                    pdfBytes = export.bytes,
                                    viewModel = viewModel
                                )
                            }
                        }
                        export.mimeType.contains("spreadsheet") || export.mimeType.contains("excel") -> {
                            viewModel.savePublicReportMirror(export.filename, export.mimeType, export.bytes)
                            viewModel.notifyExcelSaved {
                                openSafFileSafely(
                                    context = context,
                                    safUri = uri,
                                    mimeType = export.mimeType,
                                    onNoViewer = { viewModel.notifyNoExcelViewer() },
                                    suppressAutoLock = { viewModel.suppressAutoLockTemporarily(45_000L) }
                                )
                            }
                        }
                        else -> {
                            viewModel.savePublicReportMirror(export.filename, export.mimeType, export.bytes)
                            viewModel.notifyFileSaved()
                        }
                    }
                } else {
                    viewModel.notifyFileError()
                }
            }
        } else if (export != null) {
            if (export.mimeType == "application/pdf") {
                viewModel.savePublicPdfMirror(export.filename, export.bytes)
                viewModel.notifySafPickerUnavailable(savedToDocuments = true, filename = export.filename)
            } else {
                viewModel.savePublicReportMirror(export.filename, export.mimeType, export.bytes)
                viewModel.notifySafPickerUnavailable(savedToDocuments = true, filename = export.filename)
            }
        }
    }

    val openBackupFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri: Uri? ->
        if (treeUri != null) {
            runCatching {
                val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                context.contentResolver.takePersistableUriPermission(treeUri, flags)
            }
            viewModel.setCustomBackupFolderUri(treeUri.toString())
        }
    }

    val openBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val text = withContext(Dispatchers.IO) {
                    readTextFromUri(context, uri)
                }
                if (text != null) {
                    viewModel.importBackupJson(text)
                } else {
                    viewModel.notifyFileError()
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.notices.collect { notice ->
            val result = snackbarHostState.showSnackbar(
                message = notice.message,
                actionLabel = notice.undoActionLabel,
                duration = if (notice.undoActionLabel != null) SnackbarDuration.Long else SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) {
                notice.onUndo?.invoke()
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.exportRequests.collect { export ->
            viewModel.suppressAutoLockTemporarily(45_000L)
            pendingExport = export
            runCatching {
                createDocumentLauncher.launch(export)
            }.onFailure {
                pendingExport = null
                viewModel.consumePendingExportFallback()
                if (export.mimeType == "application/pdf") {
                    viewModel.savePublicPdfMirror(export.filename, export.bytes)
                    viewModel.notifySafPickerUnavailable(savedToDocuments = true, filename = export.filename)
                } else {
                    viewModel.savePublicReportMirror(export.filename, export.mimeType, export.bytes)
                    viewModel.notifySafPickerUnavailable(savedToDocuments = true, filename = export.filename)
                }
            }
        }
    }

    CompositionLocalProvider(LocalDevicePerformance provides devicePerformance) {
        MengidataTheme(
            themeMode = themeMode,
            dynamicColorEnabled = dynamicColorEnabled,
            highContrastEnabled = highContrastEnabled,
            spendingAlert = spendingAlert.severity,
            onSetThemeMode = viewModel::setThemeMode,
            onSetDynamicColor = viewModel::setDynamicColorEnabled,
            onSetHighContrast = viewModel::setHighContrastEnabled
        ) {
        val colors = LocalMengiColors.current
        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val currentDestination = navBackStackEntry?.destination
        val isSettings = currentDestination?.hasRoute(SettingsRoute::class) == true
        val isUpdateScreen = currentDestination?.hasRoute(UpdateRoute::class) == true
        val isNetworkFeesScreen = currentDestination?.hasRoute(NetworkFeesRoute::class) == true
        val isSecondaryFullScreen = isSettings || isUpdateScreen || isNetworkFeesScreen

        fun navigateTopLevel(route: Any) {
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }

        fun openSettings() {
            if (!isSettings) {
                navController.navigate(SettingsRoute) {
                    launchSingleTop = true
                }
            }
        }

        fun openUpdateScreen() {
            if (!isUpdateScreen) {
                navController.navigate(UpdateRoute) {
                    launchSingleTop = true
                }
            }
        }

        fun openNetworkFees() {
            if (!isNetworkFeesScreen) {
                navController.navigate(NetworkFeesRoute) {
                    launchSingleTop = true
                }
            }
        }

        BackHandler(enabled = drawerState.isOpen) {
            scope.launch { drawerState.close() }
        }

        if (!copyrightIntegrity.isAuthentic) {
            UnauthorizedCloneLockScreen(
                report = copyrightIntegrity,
                language = language
            )
            return@MengidataTheme
        }

        if (AppBiometricAuthenticator.isLockScreenRequired(biometricLockEnabled, pinLockEnabled, isAppUnlocked)) {
            PinLockScreen(
                businessName = settings.businessName,
                language = language,
                pinLockEnabled = pinLockEnabled,
                biometricLockEnabled = biometricLockEnabled,
                biometricStatus = appBiometricStatus,
                biometricErrorMessage = biometricLockError,
                onRequestBiometricUnlock = requestUnlockWithBiometrics,
                onOpenBiometricSettings = openBiometricEnrollSettings,
                onVerifyPin = viewModel::unlockWithPin
            )
            return@MengidataTheme
        }

        ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = {
                val drawerLedger by viewModel.zeroLossLedger.collectAsStateWithLifecycle()
                val drawerWallet by viewModel.walletSnapshot.collectAsStateWithLifecycle()
                val drawerUpdateState by viewModel.updateState.collectAsStateWithLifecycle()
                val drawerParties by viewModel.partyDirectory.collectAsStateWithLifecycle()
                val drawerInvoices by viewModel.invoices.collectAsStateWithLifecycle()
                val drawerPeriod by viewModel.selectedPeriod.collectAsStateWithLifecycle()
                val drawerPastMonthKey by viewModel.selectedPastMonthKey.collectAsStateWithLifecycle()
                val drawerNetworkFees by viewModel.networkFeeSummary.collectAsStateWithLifecycle()
                val drawerHealth by viewModel.businessHealth.collectAsStateWithLifecycle()
                val isConvertingCurrency by viewModel.isConvertingCurrency.collectAsStateWithLifecycle()
                val drawerScopedInvoicesCount = remember(drawerInvoices, drawerPeriod, drawerPastMonthKey) {
                    if (drawerPeriod == tz.mengidata.app.i18n.PeriodFilter.ALL) {
                        drawerInvoices.size
                    } else {
                        val resolvedPast = FormatUtils.resolvePastMonthKey(drawerPastMonthKey)
                        drawerInvoices.count { inv ->
                            val invDate = inv.invoice.issueDate.ifBlank { inv.invoice.createdAt.take(10) }
                            FormatUtils.isDateInPeriod(invDate, drawerPeriod, resolvedPast)
                        }
                    }
                }
                MengiSidebarSheet(
                    settings = settings,
                    zeroLossLedger = drawerLedger,
                    walletBalance = drawerWallet.totalBalance,
                    walletRealIn = drawerWallet.allCashIn,
                    walletRealOut = drawerWallet.allCashOut,
                    dependsBalance = drawerWallet.dependsBalance,
                    totalCashWithDepends = drawerWallet.totalCashWithDepends,
                    language = language,
                    updateState = drawerUpdateState,
                    privacyMaskEnabled = privacyMaskEnabled,
                    isConvertingCurrency = isConvertingCurrency,
                    partyCount = drawerParties.size,
                    invoicesCount = drawerScopedInvoicesCount,
                    networkFeesTotal = drawerNetworkFees.totalInPeriod,
                    businessHealthScore = drawerHealth.score,
                    businessHealthActionsCount = drawerHealth.diagnostics.actionPlan.size,
                    selectedRouteMatch = { route -> currentDestination?.hasRoute(route::class) == true },
                    isNetworkFeesSelected = isNetworkFeesScreen,
                    isUpdateSelected = isUpdateScreen,
                    isSettingsSelected = isSettings,
                    onSelectDestination = { route ->
                        scope.launch { drawerState.close() }
                        navigateTopLevel(route)
                    },
                    onOpenNetworkFees = {
                        scope.launch { drawerState.close() }
                        openNetworkFees()
                    },
                    onSelectCurrency = { code ->
                        viewModel.setCurrency(code)
                    },
                    onOpenBusinessHealthAdvisor = {
                        scope.launch { drawerState.close() }
                        showBusinessHealthAdvisor = true
                    },
                    onOpenAutoAccounting = {
                        scope.launch { drawerState.close() }
                        showAutoAccountingSheet = true
                    },
                    onOpenPartyDirectory = {
                        scope.launch { drawerState.close() }
                        showPartyDirectory = true
                    },
                    onOpenBusinessProfile = {
                        scope.launch { drawerState.close() }
                        showBusinessProfileSheet = true
                    },
                    onOpenUpdateScreen = {
                        scope.launch { drawerState.close() }
                        openUpdateScreen()
                    },
                    onOpenSettings = {
                        scope.launch { drawerState.close() }
                        openSettings()
                    },
                    onOpenAboutApp = {
                        scope.launch { drawerState.close() }
                        showAboutApp = true
                    },
                    onCloseDrawer = {
                        scope.launch { drawerState.close() }
                    }
                )
            }
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useNavRail = maxWidth >= 680.dp
                val showFloatingDock = !useNavRail && !isSecondaryFullScreen

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                ) {
                    LuxuryAmbientCanvasBackdrop(
                        goldTint = colors.luxuryGold,
                        accentTint = Color(0xFFD62249),
                        isDark = colors.isDark,
                        highContrast = highContrastEnabled,
                        modifier = Modifier.fillMaxSize()
                    )
                    Scaffold(
                        contentWindowInsets = WindowInsets.safeDrawing,
                        containerColor = Color.Transparent,
                        snackbarHost = {
                            SnackbarHost(
                                hostState = snackbarHostState,
                                modifier = Modifier.padding(
                                    bottom = if (showFloatingDock) 84.dp else 12.dp
                                )
                            ) { data ->
                                Snackbar(
                                    snackbarData = data,
                                    shape = RoundedCornerShape(18.dp),
                                    containerColor = MaterialTheme.colorScheme.inverseSurface,
                                    contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                                    actionColor = MaterialTheme.colorScheme.inversePrimary
                                )
                            }
                        },
                        topBar = {
                            Column(modifier = Modifier.fillMaxWidth()) {
                            CenterAlignedTopAppBar(
                                expandedHeight = 60.dp,
                                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                                    titleContentColor = MaterialTheme.colorScheme.onSurface
                                ),
                                navigationIcon = {
                                    Box(modifier = Modifier.padding(start = 6.dp)) {
                                        val navBtnInteraction = remember { MutableInteractionSource() }
                                        IconButton(
                                            onClick = {
                                                if (isSecondaryFullScreen) {
                                                    navController.popBackStack()
                                                } else {
                                                    scope.launch { drawerState.open() }
                                                }
                                            },
                                            interactionSource = navBtnInteraction,
                                            modifier = Modifier
                                                .luxuryPressScale(navBtnInteraction, pressedScale = 0.90f)
                                                .testTag(if (isSecondaryFullScreen) "settings_back_btn" else "open_sidebar_btn")
                                        ) {
                                            Surface(
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                                border = BorderStroke(1.dp, if (highContrastEnabled) colors.cardBorder else colors.luxuryGoldBorder),
                                                tonalElevation = 0.dp,
                                                shadowElevation = if (colors.isDark) 3.dp else 2.dp,
                                                modifier = Modifier
                                                    .size(38.dp)
                                                    .luxurySpecularTopEdge(19.dp, if (colors.isDark) 0.24f else 0.55f, tintColor = colors.luxuryGold)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    AnimatedContent(
                                                        targetState = isSecondaryFullScreen,
                                                        transitionSpec = {
                                                            if (devicePerformance.animationScale > 0.01f) {
                                                                (fadeIn(tween(200, easing = MengiMotion.EmphasizedDecelerate)) +
                                                                    scaleIn(initialScale = 0.86f, animationSpec = tween(200, easing = MengiMotion.EmphasizedDecelerate)))
                                                                    .togetherWith(
                                                                        fadeOut(tween(140, easing = MengiMotion.EmphasizedAccelerate)) +
                                                                            scaleOut(targetScale = 0.86f, animationSpec = tween(140, easing = MengiMotion.EmphasizedAccelerate))
                                                                    )
                                                            } else {
                                                                EnterTransition.None togetherWith ExitTransition.None
                                                            }
                                                        },
                                                        label = "topbar_nav_icon"
                                                    ) { secondary ->
                                                        Icon(
                                                            imageVector = if (secondary) Icons.AutoMirrored.Rounded.ArrowBack else Icons.Rounded.Menu,
                                                            contentDescription = if (secondary) {
                                                                tr(language, "Rudi", "Back")
                                                            } else {
                                                                tr(language, "Fungua menyu", "Open menu")
                                                            },
                                                            tint = MaterialTheme.colorScheme.onSurface,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                },
                                title = {
                                    val titleMode = when {
                                        isSettings -> 1
                                        isUpdateScreen -> 2
                                        isNetworkFeesScreen -> 3
                                        else -> 0
                                    }
                                    AnimatedContent(
                                        targetState = titleMode,
                                        transitionSpec = {
                                            if (devicePerformance.animationScale > 0.01f) {
                                                (fadeIn(tween(220, easing = MengiMotion.EmphasizedDecelerate)) +
                                                    slideInVertically(tween(220, easing = MengiMotion.EmphasizedDecelerate)) { it / 4 })
                                                    .togetherWith(
                                                        fadeOut(tween(140, easing = MengiMotion.EmphasizedAccelerate)) +
                                                            slideOutVertically(tween(140, easing = MengiMotion.EmphasizedAccelerate)) { -it / 4 }
                                                    )
                                            } else {
                                                EnterTransition.None togetherWith ExitTransition.None
                                            }
                                        },
                                        label = "topbar_title_transition"
                                    ) { mode ->
                                        when (mode) {
                                            1 -> {
                                                Text(
                                                    text = tr(language, "Mipangilio", "Settings"),
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            2 -> {
                                                Text(
                                                    text = tr(language, "Masasisho ya App", "Software Update"),
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            3 -> {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Surface(
                                                        shape = RoundedCornerShape(9.dp),
                                                        color = colors.expenseSoft,
                                                        modifier = Modifier.size(28.dp)
                                                    ) {
                                                        Box(contentAlignment = Alignment.Center) {
                                                            Icon(
                                                                imageVector = Icons.Rounded.Percent,
                                                                contentDescription = null,
                                                                tint = colors.expense,
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                        }
                                                    }
                                                    Text(
                                                        text = tr(language, "Makato ya Mitandao & Benki", "Network & Bank Fees"),
                                                        style = MaterialTheme.typography.titleMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                            else -> {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                                ) {
                                                    Surface(
                                                        shape = RoundedCornerShape(7.dp),
                                                        color = MaterialTheme.colorScheme.primaryContainer,
                                                        modifier = Modifier.size(24.dp)
                                                    ) {
                                                        Image(
                                                            painter = painterResource(id = R.drawable.mengidata_oneui_icon_1795525888393),
                                                            contentDescription = "VaultLedger",
                                                            contentScale = ContentScale.Crop,
                                                            modifier = Modifier.fillMaxSize()
                                                        )
                                                    }
                                                    Text(
                                                        text = settings.businessName.ifBlank { "VaultLedger" },
                                                        style = MaterialTheme.typography.titleMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }
                                },
                                actions = {
                                    AnimatedVisibility(
                                        visible = !isSecondaryFullScreen,
                                        enter = if (devicePerformance.animationScale > 0.01f) {
                                            fadeIn(tween(200, easing = MengiMotion.EmphasizedDecelerate)) +
                                                scaleIn(initialScale = 0.9f, animationSpec = tween(200, easing = MengiMotion.EmphasizedDecelerate))
                                        } else {
                                            EnterTransition.None
                                        },
                                        exit = if (devicePerformance.animationScale > 0.01f) {
                                            fadeOut(tween(140, easing = MengiMotion.EmphasizedAccelerate)) +
                                                scaleOut(targetScale = 0.9f, animationSpec = tween(140, easing = MengiMotion.EmphasizedAccelerate))
                                        } else {
                                            ExitTransition.None
                                        }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(end = 4.dp),
                                            horizontalArrangement = Arrangement.spacedBy(0.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            val privacyInteraction = remember { MutableInteractionSource() }
                                            IconButton(
                                                onClick = { viewModel.togglePrivacyMask() },
                                                interactionSource = privacyInteraction,
                                                modifier = Modifier
                                                    .luxuryPressScale(privacyInteraction, pressedScale = 0.92f)
                                                    .testTag("topbar_privacy_toggle_btn")
                                            ) {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = if (privacyMaskEnabled) {
                                                        MaterialTheme.colorScheme.primaryContainer
                                                    } else {
                                                        MaterialTheme.colorScheme.surfaceContainerLow
                                                    },
                                                    border = BorderStroke(
                                                        1.dp,
                                                        if (privacyMaskEnabled) {
                                                            colors.luxuryGold.copy(alpha = 0.72f)
                                                        } else if (highContrastEnabled) {
                                                            colors.cardBorder
                                                        } else {
                                                            colors.luxuryGoldBorder
                                                        }
                                                    ),
                                                    tonalElevation = 0.dp,
                                                    shadowElevation = if (colors.isDark) 3.dp else 2.dp,
                                                    modifier = Modifier
                                                        .size(38.dp)
                                                        .luxurySpecularTopEdge(19.dp, if (colors.isDark) 0.24f else 0.55f, tintColor = colors.luxuryGold)
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        AnimatedContent(
                                                            targetState = privacyMaskEnabled,
                                                            transitionSpec = {
                                                                if (devicePerformance.animationScale > 0.01f) {
                                                                    (fadeIn(tween(200)) + scaleIn(initialScale = 0.80f, animationSpec = MengiMotion.snappySpring()))
                                                                        .togetherWith(fadeOut(tween(120)) + scaleOut(targetScale = 0.80f, animationSpec = tween(120)))
                                                                } else {
                                                                    EnterTransition.None togetherWith ExitTransition.None
                                                                }
                                                            },
                                                            label = "privacy_eye_icon"
                                                        ) { masked ->
                                                            Icon(
                                                                imageVector = if (masked) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                                                contentDescription = tr(language, "Ficha au onyesha salio", "Toggle balance visibility"),
                                                                tint = if (masked) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                                                modifier = Modifier.size(18.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                            val searchInteraction = remember { MutableInteractionSource() }
                                            IconButton(
                                                onClick = { showGlobalSearch = true },
                                                interactionSource = searchInteraction,
                                                modifier = Modifier
                                                    .luxuryPressScale(searchInteraction, pressedScale = 0.90f)
                                                    .testTag("topbar_global_search_btn")
                                            ) {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = if (showGlobalSearch) {
                                                        MaterialTheme.colorScheme.primaryContainer
                                                    } else {
                                                        MaterialTheme.colorScheme.surfaceContainerLow
                                                    },
                                                    border = BorderStroke(
                                                        1.dp,
                                                        if (showGlobalSearch) {
                                                            colors.luxuryGold.copy(alpha = 0.72f)
                                                        } else if (highContrastEnabled) {
                                                            colors.cardBorder
                                                        } else {
                                                            colors.luxuryGoldBorder
                                                        }
                                                    ),
                                                    tonalElevation = 0.dp,
                                                    shadowElevation = if (colors.isDark) 3.dp else 2.dp,
                                                    modifier = Modifier
                                                        .size(38.dp)
                                                        .luxurySpecularTopEdge(19.dp, if (colors.isDark) 0.24f else 0.55f, tintColor = colors.luxuryGold)
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Search,
                                                            contentDescription = tr(language, "Utafutaji wa haraka", "Global search"),
                                                            tint = if (showGlobalSearch) {
                                                                MaterialTheme.colorScheme.onPrimaryContainer
                                                            } else {
                                                                MaterialTheme.colorScheme.onSurface
                                                            },
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(
                                        if (highContrastEnabled) {
                                            Brush.horizontalGradient(listOf(colors.cardBorder, colors.cardBorder))
                                        } else {
                                            Brush.horizontalGradient(
                                                colorStops = arrayOf(
                                                    0.00f to colors.cardBorder.copy(alpha = 0.30f),
                                                    0.50f to colors.luxuryGold.copy(alpha = 0.45f),
                                                    1.00f to colors.cardBorder.copy(alpha = 0.30f)
                                                )
                                            )
                                        }
                                    )
                            )
                            AnimatedVisibility(
                                visible = spendingAlert.severity != SpendingAlertSeverity.NORMAL && !isSecondaryFullScreen,
                                enter = MengiMotion.luxuryBannerEnter(devicePerformance.animationScale),
                                exit = MengiMotion.luxuryBannerExit(devicePerformance.animationScale)
                            ) {
                                val isCritical = spendingAlert.severity == SpendingAlertSeverity.CRITICAL
                                val stripBg = if (isCritical) colors.expenseSoft else colors.warningSoft
                                val stripInk = if (isCritical) colors.expense else colors.warning
                                val stripBorder = stripInk.copy(alpha = 0.45f)
                                val bannerInteraction = remember { MutableInteractionSource() }
                                Surface(
                                    onClick = { navigateTopLevel(TransactionsRoute) },
                                    interactionSource = bannerInteraction,
                                    color = stripBg,
                                    border = BorderStroke(0.8.dp, stripBorder),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .luxuryPressScale(bannerInteraction, pressedScale = 0.985f)
                                        .testTag("spending_alert_global_banner")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        PulsingStatusDot(color = stripInk, size = 8.dp)
                                        Icon(
                                            imageVector = Icons.Rounded.WarningAmber,
                                            contentDescription = null,
                                            tint = stripInk,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = if (language == AppLanguage.EN) {
                                                spendingAlert.headlineEn
                                            } else {
                                                spendingAlert.headlineSw
                                            },
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = stripInk,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = tr(language, "Kagua →", "Review →"),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = stripInk
                                        )
                                    }
                                }
                            }
                            }
                        }
                    ) { innerPadding ->
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            if (useNavRail && !isSettings) {
                                NavigationRail(
                                    modifier = Modifier.fillMaxHeight(),
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .verticalScroll(rememberScrollState()),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        PrimaryDestinations.forEach { dest ->
                                            val selected = currentDestination?.hasRoute(dest.route::class) == true
                                            NavigationRailItem(
                                                selected = selected,
                                                onClick = { navigateTopLevel(dest.route) },
                                                icon = { Icon(dest.icon, contentDescription = dest.labelEn) },
                                                label = {
                                                    Text(
                                                        text = if (language == AppLanguage.EN) dest.labelEn else dest.labelSw,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                },
                                                colors = NavigationRailItemDefaults.colors(
                                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                                ),
                                                modifier = Modifier.testTag(dest.tag)
                                            )
                                        }
                                        val invoicesSelected = currentDestination?.hasRoute(InvoicesRoute::class) == true
                                        NavigationRailItem(
                                            selected = invoicesSelected,
                                            onClick = { navigateTopLevel(InvoicesRoute) },
                                            icon = {
                                                Icon(
                                                    Icons.Rounded.Description,
                                                    contentDescription = tr(language, "Ankara", "Invoices")
                                                )
                                            },
                                            label = {
                                                Text(
                                                    text = tr(language, "Ankara", "Invoices"),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            },
                                            colors = NavigationRailItemDefaults.colors(
                                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                                indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                            ),
                                            modifier = Modifier.testTag("rail_invoices_btn")
                                        )
                                        val hubSelected = currentDestination?.hasRoute(HubRoute::class) == true
                                        NavigationRailItem(
                                            selected = hubSelected,
                                            onClick = { navigateTopLevel(HubRoute) },
                                            icon = {
                                                Icon(
                                                    Icons.Rounded.Savings,
                                                    contentDescription = tr(language, "Akiba", "Savings")
                                                )
                                            },
                                            label = {
                                                Text(
                                                    text = tr(language, "Akiba", "Savings"),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            },
                                            colors = NavigationRailItemDefaults.colors(
                                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                                indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                            ),
                                            modifier = Modifier.testTag("rail_hub_btn")
                                        )
                                        NavigationRailItem(
                                            selected = isNetworkFeesScreen,
                                            onClick = { openNetworkFees() },
                                            icon = {
                                                Icon(
                                                    Icons.Rounded.Percent,
                                                    contentDescription = tr(language, "Makato", "Fees")
                                                )
                                            },
                                            label = {
                                                Text(
                                                    text = tr(language, "Makato", "Fees"),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            },
                                            colors = NavigationRailItemDefaults.colors(
                                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                                indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                            ),
                                            modifier = Modifier.testTag("rail_fees_btn")
                                        )
                                    }
                                    androidx.compose.material3.HorizontalDivider(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                                        color = colors.cardBorder.copy(alpha = 0.65f)
                                    )
                                    NavigationRailItem(
                                        selected = isSettings,
                                        onClick = { openSettings() },
                                        icon = {
                                            Icon(
                                                Icons.Rounded.Settings,
                                                contentDescription = tr(language, "Mipangilio", "Settings")
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = tr(language, "Mipangilio", "Settings"),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        modifier = Modifier.testTag("rail_settings_btn")
                                    )
                                }
                                VerticalDivider(
                                    thickness = 0.8.dp,
                                    color = colors.cardBorder.copy(alpha = 0.7f)
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            ) {
                                val animationsActive = devicePerformance.animationScale > 0.01f
                                val enterMs = devicePerformance.scaledDuration(370).coerceIn(190, 460)
                                val exitMs = devicePerformance.scaledDuration(235).coerceIn(130, 300)
                                val secondaryEnter: () -> EnterTransition = {
                                    if (!animationsActive) {
                                        EnterTransition.None
                                    } else {
                                        slideInHorizontally(
                                            animationSpec = tween(enterMs, easing = MengiMotion.EmphasizedDecelerate)
                                        ) { it / 3 } + fadeIn(
                                            animationSpec = tween(enterMs, easing = MengiMotion.EmphasizedDecelerate)
                                        ) + scaleIn(
                                            initialScale = 0.93f,
                                            animationSpec = tween(enterMs, easing = MengiMotion.EmphasizedDecelerate)
                                        )
                                    }
                                }
                                val secondaryExit: () -> ExitTransition = {
                                    if (!animationsActive) {
                                        ExitTransition.None
                                    } else {
                                        slideOutHorizontally(
                                            animationSpec = tween(exitMs, easing = MengiMotion.EmphasizedAccelerate)
                                        ) { -it / 5 } + fadeOut(
                                            animationSpec = tween(exitMs, easing = MengiMotion.EmphasizedAccelerate)
                                        ) + scaleOut(
                                            targetScale = 0.95f,
                                            animationSpec = tween(exitMs, easing = MengiMotion.EmphasizedAccelerate)
                                        )
                                    }
                                }
                                val secondaryPopEnter: () -> EnterTransition = {
                                    if (!animationsActive) {
                                        EnterTransition.None
                                    } else {
                                        slideInHorizontally(
                                            animationSpec = tween(enterMs, easing = MengiMotion.EmphasizedDecelerate)
                                        ) { -it / 5 } + fadeIn(
                                            animationSpec = tween(enterMs, easing = MengiMotion.EmphasizedDecelerate)
                                        ) + scaleIn(
                                            initialScale = 0.95f,
                                            animationSpec = tween(enterMs, easing = MengiMotion.EmphasizedDecelerate)
                                        )
                                    }
                                }
                                val secondaryPopExit: () -> ExitTransition = {
                                    if (!animationsActive) {
                                        ExitTransition.None
                                    } else {
                                        slideOutHorizontally(
                                            animationSpec = tween(exitMs, easing = MengiMotion.EmphasizedAccelerate)
                                        ) { it / 3 } + fadeOut(
                                            animationSpec = tween(exitMs, easing = MengiMotion.EmphasizedAccelerate)
                                        ) + scaleOut(
                                            targetScale = 0.93f,
                                            animationSpec = tween(exitMs, easing = MengiMotion.EmphasizedAccelerate)
                                        )
                                    }
                                }
                                NavHost(
                                    navController = navController,
                                    startDestination = DashboardRoute,
                                    enterTransition = {
                                        if (!animationsActive) {
                                            EnterTransition.None
                                        } else {
                                            fadeIn(tween(enterMs, easing = MengiMotion.EmphasizedDecelerate)) +
                                                scaleIn(
                                                    initialScale = 0.925f,
                                                    animationSpec = tween(enterMs, easing = MengiMotion.EmphasizedDecelerate)
                                                ) +
                                                slideInVertically(
                                                    animationSpec = tween(enterMs, easing = MengiMotion.EmphasizedDecelerate)
                                                ) { it / 12 }
                                        }
                                    },
                                    exitTransition = {
                                        if (!animationsActive) {
                                            ExitTransition.None
                                        } else {
                                            fadeOut(tween(exitMs, easing = MengiMotion.EmphasizedAccelerate)) +
                                                scaleOut(
                                                    targetScale = 0.955f,
                                                    animationSpec = tween(exitMs, easing = MengiMotion.EmphasizedAccelerate)
                                                ) +
                                                slideOutVertically(
                                                    animationSpec = tween(exitMs, easing = MengiMotion.EmphasizedAccelerate)
                                                ) { -it / 20 }
                                        }
                                    },
                                    popEnterTransition = {
                                        if (!animationsActive) {
                                            EnterTransition.None
                                        } else {
                                            fadeIn(tween(enterMs, easing = MengiMotion.EmphasizedDecelerate)) +
                                                scaleIn(
                                                    initialScale = 0.94f,
                                                    animationSpec = tween(enterMs, easing = MengiMotion.EmphasizedDecelerate)
                                                ) +
                                                slideInVertically(
                                                    animationSpec = tween(enterMs, easing = MengiMotion.EmphasizedDecelerate)
                                                ) { -it / 18 }
                                        }
                                    },
                                    popExitTransition = {
                                        if (!animationsActive) {
                                            ExitTransition.None
                                        } else {
                                            fadeOut(tween(exitMs, easing = MengiMotion.EmphasizedAccelerate)) +
                                                scaleOut(
                                                    targetScale = 0.94f,
                                                    animationSpec = tween(exitMs, easing = MengiMotion.EmphasizedAccelerate)
                                                ) +
                                                slideOutVertically(
                                                    animationSpec = tween(exitMs, easing = MengiMotion.EmphasizedAccelerate)
                                                ) { it / 16 }
                                        }
                                    }
                                ) {
                                    composable<DashboardRoute> {
                                        val metrics by viewModel.dashboardMetrics.collectAsStateWithLifecycle()
                                        val walletSnapshot by viewModel.walletSnapshot.collectAsStateWithLifecycle()
                                        val detectedAccountsSummary by viewModel.detectedAccountsSummary.collectAsStateWithLifecycle()
                                        val notificationListenerEnabled by viewModel.notificationListenerEnabled.collectAsStateWithLifecycle()
                                        val pendingIncomingAlerts by viewModel.pendingIncomingAlerts.collectAsStateWithLifecycle()
                                        val zeroLossLedger by viewModel.zeroLossLedger.collectAsStateWithLifecycle()
                                        val businessHealth by viewModel.businessHealth.collectAsStateWithLifecycle()
                                        val partyDirectory by viewModel.partyDirectory.collectAsStateWithLifecycle()
                                        val selectedPeriod by viewModel.selectedPeriod.collectAsStateWithLifecycle()
                                        val selectedPastMonthKey by viewModel.selectedPastMonthKey.collectAsStateWithLifecycle()
                                        val updateState by viewModel.updateState.collectAsStateWithLifecycle()
                                        DashboardScreen(
                                            metrics = metrics,
                                            walletSnapshot = walletSnapshot,
                                            detectedAccountsSummary = detectedAccountsSummary,
                                            notificationListenerEnabled = notificationListenerEnabled,
                                            pendingIncomingAlertsCount = pendingIncomingAlerts.size,
                                            zeroLossLedger = zeroLossLedger,
                                            businessHealth = businessHealth,
                                            knownParties = partyDirectory,
                                            privacyMaskEnabled = privacyMaskEnabled,
                                            settings = settings,
                                            selectedPeriod = selectedPeriod,
                                            selectedPastMonthKey = selectedPastMonthKey,
                                            language = language,
                                            updateState = updateState,
                                            onSelectPeriod = viewModel::setSelectedPeriod,
                                            onSelectPastMonth = viewModel::setSelectedPastMonthKey,
                                            onOpenWallet = { navigateTopLevel(WalletRoute) },
                                            onOpenTransactions = { navigateTopLevel(TransactionsRoute) },
                                            onOpenPendingTransactions = {
                                                requestedTxnTab = "pending"
                                                requestedPendingFilter = "all"
                                                requestedTxnTabTrigger++
                                                navigateTopLevel(TransactionsRoute)
                                            },
                                            onOpenPendingIncomingTransactions = {
                                                requestedTxnTab = "pending"
                                                requestedPendingFilter = "income"
                                                requestedTxnTabTrigger++
                                                navigateTopLevel(TransactionsRoute)
                                            },
                                            onOpenInvoices = { navigateTopLevel(InvoicesRoute) },
                                            onOpenBills = { navigateTopLevel(BillsRoute) },
                                            onOpenHub = { navigateTopLevel(HubRoute) },
                                            onOpenNetworkFees = { navigateTopLevel(NetworkFeesRoute) },
                                            onOpenSettings = { navController.navigate(SettingsRoute) },
                                            onQuickAddTransaction = {
                                                quickAddTxnTrigger++
                                                navigateTopLevel(TransactionsRoute)
                                            },
                                            onSaveSmartAutoEntry = viewModel::saveSmartAutoEntry,
                                            onExportColorExcel = viewModel::exportColorExcelReport,
                                            onDownloadUpdate = { info -> viewModel.startUpdateDownloadAndInstall(info, installImmediately = true) },
                                            onCancelDownloadUpdate = viewModel::cancelUpdateDownload,
                                            onOpenInstallPermissionSettings = {
                                                runCatching { context.startActivity(viewModel.openInstallPermissionSettings()) }
                                            },
                                            onOpenUpdateScreen = { openUpdateScreen() },
                                            onInstallReadyApk = viewModel::installReadyUpdate
                                        )
                                    }

                                    composable<WalletRoute> {
                                        val walletSnapshot by viewModel.walletSnapshot.collectAsStateWithLifecycle()
                                        val detectedAccountsSummary by viewModel.detectedAccountsSummary.collectAsStateWithLifecycle()
                                        val notificationListenerEnabled by viewModel.notificationListenerEnabled.collectAsStateWithLifecycle()
                                        val autoSyncDetectedBalances by viewModel.autoSyncDetectedBalances.collectAsStateWithLifecycle()
                                        val pendingIncomingAlerts by viewModel.pendingIncomingAlerts.collectAsStateWithLifecycle()
                                        val allBills by viewModel.bills.collectAsStateWithLifecycle()
                                        val categories by viewModel.categories.collectAsStateWithLifecycle()
                                        val selectedPeriod by viewModel.selectedPeriod.collectAsStateWithLifecycle()
                                        val selectedPastMonthKey by viewModel.selectedPastMonthKey.collectAsStateWithLifecycle()
                                        val metrics by viewModel.dashboardMetrics.collectAsStateWithLifecycle()
                                        val unpaidHouseholdBills = remember(allBills, selectedPeriod, selectedPastMonthKey) {
                                            val resolvedPast = FormatUtils.resolvePastMonthKey(selectedPastMonthKey)
                                            val todayIso = FormatUtils.todayIso()
                                            allBills.filter { b ->
                                                !b.paid && AutoAccountingEngine.isHouseholdBill(b) && (
                                                    selectedPeriod == tz.mengidata.app.i18n.PeriodFilter.ALL ||
                                                        FormatUtils.isDateInPeriod(
                                                            tz.mengidata.app.data.accounting.BillsComparisonEngine.normalizeDayIso(
                                                                b.dueDate.ifBlank { b.createdAt },
                                                                todayIso
                                                            ),
                                                            selectedPeriod,
                                                            resolvedPast
                                                        )
                                                    )
                                            }
                                        }
                                        WalletScreen(
                                            snapshot = walletSnapshot,
                                            unpaidHouseholdBills = unpaidHouseholdBills,
                                            categories = categories,
                                            selectedPeriod = selectedPeriod,
                                            selectedPastMonthKey = selectedPastMonthKey,
                                            completedPastMonths = metrics.completedPastMonths,
                                            currency = settings.currency.ifBlank { "TZS" },
                                            language = language,
                                            privacyMaskEnabled = privacyMaskEnabled,
                                            onSelectPeriod = viewModel::setSelectedPeriod,
                                            onSelectPastMonth = viewModel::setSelectedPastMonthKey,
                                            onDepositToWallet = { amt, ch, desc, party ->
                                                viewModel.depositToWallet(amt, ch, desc, party)
                                            },
                                            onWithdrawOutOfWallet = { amt, ch, desc, party, cat, fee, coverFromSystem ->
                                                viewModel.withdrawOutOfWallet(
                                                    amount = amt,
                                                    channel = ch,
                                                    description = desc,
                                                    party = party,
                                                    category = cat,
                                                    feeAmount = fee,
                                                    coverFromSystemWallet = coverFromSystem
                                                )
                                            },
                                            onWithdrawFromWallet = { amt, ch, desc, party, cat, fee ->
                                                viewModel.withdrawFromWallet(amt, ch, desc, party, category = cat, feeAmount = fee)
                                            },
                                            onWithdrawToDepends = { amt, fromCh, note, fee ->
                                                viewModel.withdrawFromWalletToDepends(amt, fromCh, note, feeAmount = fee)
                                            },
                                            onSpendFromDepends = { amt, desc, cat, party ->
                                                viewModel.spendFromDepends(amt, desc, cat, party)
                                            },
                                            onReturnDependsToWallet = { amt, toCh, note ->
                                                viewModel.returnDependsToWallet(amt, toCh, note)
                                            },
                                            onWithdrawForHouseholdBill = { amt, ch, desc, payee, existingBillId, fee ->
                                                viewModel.withdrawFromWalletForHouseholdBill(amt, ch, desc, payee, existingBillId, feeAmount = fee)
                                            },
                                            onTransferBetweenWallets = { from, to, amt, note, fee ->
                                                viewModel.transferBetweenWallets(from, to, amt, note, feeAmount = fee)
                                            },
                                            onReconcileWalletBalance = { ch, actualBal, note ->
                                                val reconcileDate = if (selectedPeriod == tz.mengidata.app.i18n.PeriodFilter.LAST_MONTHS) {
                                                    val resolvedPast = FormatUtils.resolvePastMonthKey(selectedPastMonthKey)
                                                    runCatching {
                                                        java.time.YearMonth.parse(resolvedPast).atEndOfMonth().toString()
                                                    }.getOrElse { FormatUtils.todayIso() }
                                                } else {
                                                    FormatUtils.todayIso()
                                                }
                                                viewModel.reconcileWalletChannelBalance(ch, actualBal, note, reconcileDate)
                                            },
                                            onDeleteTransaction = viewModel::deleteTransaction,
                                            onOpenNetworkFees = { openNetworkFees() },
                                            onOpenTransactions = { navigateTopLevel(TransactionsRoute) },
                                            onOpenPendingTransactions = {
                                                requestedTxnTab = "pending"
                                                requestedPendingFilter = "all"
                                                requestedTxnTabTrigger++
                                                navigateTopLevel(TransactionsRoute)
                                            },
                                            onOpenInvoices = { navigateTopLevel(InvoicesRoute) },
                                            onOpenBills = { navigateTopLevel(BillsRoute) },
                                            onOpenSavings = { navigateTopLevel(HubRoute) },
                                            detectedAccountsSummary = detectedAccountsSummary,
                                            notificationListenerEnabled = notificationListenerEnabled,
                                            autoSyncDetectedBalances = autoSyncDetectedBalances,
                                            onOpenNotificationListenerSettings = {
                                                viewModel.suppressAutoLockTemporarily(45_000L)
                                                runCatching {
                                                    context.startActivity(viewModel.openNotificationListenerSettings())
                                                }
                                            },
                                            onToggleAutoSyncDetectedBalances = viewModel::setAutoSyncDetectedBalances,
                                            onScanAccountAlerts = viewModel::scanAndSaveAccountAlerts,
                                            onSaveManualDetectedAccount = viewModel::saveManualDetectedAccount,
                                            onSyncDetectedChannelToWallet = viewModel::syncDetectedChannelToWallet,
                                            onSyncAllDetectedAccountsToWallet = viewModel::syncAllDetectedAccountsToWallet,
                                            onDeleteDetectedAccount = viewModel::deleteDetectedAccount,
                                            pendingIncomingAlerts = pendingIncomingAlerts,
                                            onApproveIncomingAlert = viewModel::approveIncomingDetectedAlert,
                                            onDismissIncomingAlert = viewModel::dismissIncomingDetectedAlert
                                        )
                                    }

                                    composable<TransactionsRoute> {
                                        val transactions by viewModel.transactions.collectAsStateWithLifecycle()
                                        val pendingTransactions by viewModel.pendingTransactions.collectAsStateWithLifecycle()
                                        val categories by viewModel.categories.collectAsStateWithLifecycle()
                                        val categoryAnalytics by viewModel.categoryAnalytics.collectAsStateWithLifecycle()
                                        val partyDirectory by viewModel.partyDirectory.collectAsStateWithLifecycle()
                                        val selectedPeriod by viewModel.selectedPeriod.collectAsStateWithLifecycle()
                                        val selectedPastMonthKey by viewModel.selectedPastMonthKey.collectAsStateWithLifecycle()
                                        val metrics by viewModel.dashboardMetrics.collectAsStateWithLifecycle()
                                        val walletSnapshot by viewModel.walletSnapshot.collectAsStateWithLifecycle()
                                        TransactionsScreen(
                                            transactions = transactions,
                                            pendingTransactions = pendingTransactions,
                                            categories = categories,
                                            categoryAnalytics = categoryAnalytics,
                                            knownParties = partyDirectory,
                                            selectedPeriod = selectedPeriod,
                                            selectedPastMonthKey = selectedPastMonthKey,
                                            completedPastMonths = metrics.completedPastMonths,
                                            dependsBalance = walletSnapshot.dependsBalance,
                                            currency = settings.currency.ifBlank { "TZS" },
                                            language = language,
                                            openEditorTrigger = quickAddTxnTrigger,
                                            initialTabRequestTrigger = requestedTxnTabTrigger,
                                            initialTabRequest = requestedTxnTab,
                                            initialPendingFilterRequest = requestedPendingFilter,
                                            onSelectPeriod = viewModel::setSelectedPeriod,
                                            onSelectPastMonth = viewModel::setSelectedPastMonthKey,
                                            onSaveTransaction = { txn, fee -> viewModel.saveTransaction(txn, fee) },
                                            onDuplicateTransaction = viewModel::duplicateTransaction,
                                            onShareTransactionReceipt = { txn ->
                                                val send = viewModel.buildShareTransactionReceiptIntent(txn)
                                                runCatching { context.startActivity(Intent.createChooser(send, null)) }
                                            },
                                            onDeleteTransaction = viewModel::deleteTransaction,
                                            onSavePendingTransaction = viewModel::savePendingTransaction,
                                            onRecordPendingPayment = viewModel::recordPendingPayment,
                                            onCompletePendingTransaction = viewModel::completePendingTransaction,
                                            onDeletePendingTransaction = viewModel::deletePendingTransaction,
                                            onSaveCategory = viewModel::saveCategory,
                                            onDeleteCategory = { viewModel.deleteCategory(it) },
                                            onRestoreDefaultCategories = viewModel::restoreDefaultCategories,
                                            onExportStatementPdf = { period -> viewModel.openStatementPdfPreview(period) },
                                            onExportTransactionsCsv = viewModel::exportTransactionsCsv,
                                            onExportCategoryAnalyticsCsv = viewModel::exportCategoryAnalyticsCsv
                                        )
                                    }

                                    composable<InvoicesRoute> {
                                        val invoices by viewModel.invoices.collectAsStateWithLifecycle()
                                        val transactions by viewModel.transactions.collectAsStateWithLifecycle()
                                        val partyDirectory by viewModel.partyDirectory.collectAsStateWithLifecycle()
                                        val savedPublicPdfs by viewModel.savedPublicPdfs.collectAsStateWithLifecycle()
                                        val phonePermissions by viewModel.phonePermissions.collectAsStateWithLifecycle()
                                        val selectedPeriod by viewModel.selectedPeriod.collectAsStateWithLifecycle()
                                        val selectedPastMonthKey by viewModel.selectedPastMonthKey.collectAsStateWithLifecycle()
                                        val metrics by viewModel.dashboardMetrics.collectAsStateWithLifecycle()
                                        val invoiceWalletMethods = remember(transactions) {
                                            transactions
                                                .filter { it.source == "invoice" && !it.linkedId.isNullOrBlank() }
                                                .associate { it.linkedId!! to it.method }
                                        }
                                        InvoicesScreen(
                                            invoices = invoices,
                                            knownParties = partyDirectory,
                                            selectedPeriod = selectedPeriod,
                                            selectedPastMonthKey = selectedPastMonthKey,
                                            completedPastMonths = metrics.completedPastMonths,
                                            onSelectPeriod = viewModel::setSelectedPeriod,
                                            onSelectPastMonth = viewModel::setSelectedPastMonthKey,
                                            settings = settings,
                                            language = language,
                                            generateNextNumber = viewModel::generateNextInvoiceNumber,
                                            onSaveInvoice = viewModel::saveInvoice,
                                            onMarkPaid = viewModel::markInvoicePaid,
                                            onRecordPayment = viewModel::recordInvoicePayment,
                                            onDuplicateInvoice = viewModel::duplicateInvoice,
                                            onShareInvoice = { inv ->
                                                val text = viewModel.buildInvoiceShareText(inv)
                                                val send = Intent(Intent.ACTION_SEND).apply {
                                                    type = "text/plain"
                                                    putExtra(Intent.EXTRA_SUBJECT, "Ankara ${inv.invoice.number}")
                                                    putExtra(Intent.EXTRA_TEXT, text)
                                                }
                                                runCatching { context.startActivity(Intent.createChooser(send, null)) }
                                            },
                                            onShareInvoicePdf = { inv ->
                                                scope.launch {
                                                    viewModel.suppressAutoLockTemporarily(45_000L)
                                                    val pdfIntent = withContext(Dispatchers.IO) {
                                                        viewModel.buildShareInvoicePdfIntent(inv)
                                                    }
                                                    if (pdfIntent != null) {
                                                        val chooser = Intent.createChooser(pdfIntent, null).apply {
                                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                        }
                                                        runCatching { context.startActivity(chooser) }
                                                    } else {
                                                        viewModel.exportInvoicePdf(inv)
                                                    }
                                                }
                                            },
                                            onMarkUnpaid = viewModel::markInvoiceUnpaid,
                                            onDeleteInvoice = viewModel::deleteInvoice,
                                            onOpenPdf = { inv ->
                                                viewModel.openInvoicePdfPreview(inv)
                                            },
                                            onExportPdf = viewModel::exportInvoicePdf,
                                            onPrintPdf = { inv -> viewModel.printInvoicePdf(context, inv) },
                                            invoiceWalletMethods = invoiceWalletMethods,
                                            savedPublicPdfs = savedPublicPdfs,
                                            storageManagerGranted = phonePermissions.storageManagerGranted,
                                            onRequestManageStoragePermission = requestManageStoragePermission,
                                            onRefreshSavedPublicPdfs = viewModel::refreshSavedPublicPdfs,
                                            onOpenSavedPublicPdf = { pdf ->
                                                viewModel.openSavedPublicPdfPreview(pdf)
                                            },
                                            onShareSavedPublicPdf = { pdf ->
                                                viewModel.suppressAutoLockTemporarily(45_000L)
                                                val shareIntent = viewModel.buildShareSavedPublicPdfIntent(pdf)
                                                if (shareIntent != null) {
                                                    val chooser = Intent.createChooser(shareIntent, null).apply {
                                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                    }
                                                    runCatching { context.startActivity(chooser) }
                                                }
                                            },
                                            onDeleteSavedPublicPdf = viewModel::deleteSavedPublicPdf
                                        )
                                    }

                                    composable<BillsRoute> {
                                        val bills by viewModel.bills.collectAsStateWithLifecycle()
                                        val transactions by viewModel.transactions.collectAsStateWithLifecycle()
                                        val categories by viewModel.categories.collectAsStateWithLifecycle()
                                        val zeroLossLedger by viewModel.zeroLossLedger.collectAsStateWithLifecycle()
                                        val billsComparison by viewModel.billsComparison.collectAsStateWithLifecycle()
                                        val selectedBillMonthKey by viewModel.selectedBillMonthKey.collectAsStateWithLifecycle()
                                        val partyDirectory by viewModel.partyDirectory.collectAsStateWithLifecycle()
                                        BillsScreen(
                                            bills = bills,
                                            transactions = transactions,
                                            categories = categories,
                                            zeroLossLedger = zeroLossLedger,
                                            comparisonOverride = billsComparison,
                                            selectedMonthKey = selectedBillMonthKey,
                                            onSelectMonth = viewModel::selectBillMonth,
                                            knownParties = partyDirectory,
                                            currency = settings.currency.ifBlank { "TZS" },
                                            language = language,
                                            onSaveBill = { bill, fee -> viewModel.saveBill(bill, fee) },
                                            onTogglePaid = viewModel::toggleBillPaid,
                                            onDuplicateBill = viewModel::duplicateBill,
                                            onPayAllDueBills = viewModel::payAllDueBills,
                                            onScheduleNextMonth = viewModel::scheduleNextRecurringBill,
                                            onDeleteBill = viewModel::deleteBill,
                                            onSaveAutoExpense = { txn -> viewModel.saveTransaction(txn) },
                                            onDeleteAutoExpense = viewModel::deleteTransaction,
                                            onSaveCategory = viewModel::saveCategory,
                                            onDeleteCategory = { viewModel.deleteCategory(it) },
                                            onRestoreDefaultCategories = viewModel::restoreDefaultCategories,
                                            onExportBillsCsv = viewModel::exportBillsCsv
                                        )
                                    }

                                    composable<HubRoute> {
                                        val savingsGoals by viewModel.savingsGoals.collectAsStateWithLifecycle()
                                        val savingsLogs by viewModel.savingsLogs.collectAsStateWithLifecycle()
                                        val partyDirectory by viewModel.partyDirectory.collectAsStateWithLifecycle()
                                        val selectedPeriod by viewModel.selectedPeriod.collectAsStateWithLifecycle()
                                        val selectedPastMonthKey by viewModel.selectedPastMonthKey.collectAsStateWithLifecycle()
                                        HubScreen(
                                            savingsGoals = savingsGoals,
                                            savingsLogs = savingsLogs,
                                            knownParties = partyDirectory,
                                            selectedPeriod = selectedPeriod,
                                            selectedPastMonthKey = selectedPastMonthKey,
                                            onSelectPeriod = viewModel::setSelectedPeriod,
                                            onSelectPastMonth = viewModel::setSelectedPastMonthKey,
                                            currency = settings.currency.ifBlank { "TZS" },
                                            language = language,
                                            onSaveGoal = { goal, syncWithWallet, walletMethod, initialDateIso ->
                                                viewModel.saveSavingsGoal(goal, syncWithWallet, walletMethod, initialDateIso)
                                            },
                                            onDeleteGoal = viewModel::deleteSavingsGoal,
                                            onRecordSavingsTxn = { goalId, type, amount, note, partyName, syncWithWallet, walletMethod, dateIso ->
                                                viewModel.recordSavingsTransaction(
                                                    goalId = goalId,
                                                    type = type,
                                                    amount = amount,
                                                    note = note,
                                                    partyName = partyName,
                                                    syncWithWallet = syncWithWallet,
                                                    walletMethod = walletMethod,
                                                    dateIso = dateIso
                                                )
                                            },
                                            onExportSavingsCsv = viewModel::exportSavingsCsv
                                        )
                                    }

                                    composable<NetworkFeesRoute>(
                                        enterTransition = { secondaryEnter() },
                                        exitTransition = { secondaryExit() },
                                        popEnterTransition = { secondaryPopEnter() },
                                        popExitTransition = { secondaryPopExit() }
                                    ) {
                                        val transactions by viewModel.transactions.collectAsStateWithLifecycle()
                                        val metrics by viewModel.dashboardMetrics.collectAsStateWithLifecycle()
                                        val selectedPeriod by viewModel.selectedPeriod.collectAsStateWithLifecycle()
                                        val selectedPastMonthKey by viewModel.selectedPastMonthKey.collectAsStateWithLifecycle()
                                        NetworkFeesScreen(
                                            transactions = transactions,
                                            completedPastMonths = metrics.completedPastMonths,
                                            selectedPeriod = selectedPeriod,
                                            selectedPastMonthKey = selectedPastMonthKey,
                                            onSelectPeriod = viewModel::setSelectedPeriod,
                                            onSelectPastMonth = viewModel::setSelectedPastMonthKey,
                                            currency = settings.currency.ifBlank { "TZS" },
                                            language = language,
                                            privacyMaskEnabled = privacyMaskEnabled,
                                            onRecordNetworkFee = { amt, ch, desc, date ->
                                                viewModel.recordNetworkFee(amt, ch, desc, date)
                                            },
                                            onDeleteTransaction = viewModel::deleteTransaction,
                                            onScanSmsAlerts = { rawText, alsoSyncWallet ->
                                                viewModel.scanAndSaveAccountAlerts(rawText, alsoSyncWallet)
                                            }
                                        )
                                    }

                                    composable<UpdateRoute>(
                                        enterTransition = { secondaryEnter() },
                                        exitTransition = { secondaryExit() },
                                        popEnterTransition = { secondaryPopEnter() },
                                        popExitTransition = { secondaryPopExit() }
                                    ) {
                                        val autoUpdateEnabled by viewModel.autoUpdateEnabled.collectAsStateWithLifecycle()
                                        val lastUpdateCheckMs by viewModel.lastUpdateCheckMs.collectAsStateWithLifecycle()
                                        val updateState by viewModel.updateState.collectAsStateWithLifecycle()
                                        UpdateScreen(
                                            language = language,
                                            autoUpdateEnabled = autoUpdateEnabled,
                                            updateState = updateState,
                                            devicePerformance = devicePerformance,
                                            lastCheckedMs = lastUpdateCheckMs,
                                            onSetAutoUpdate = viewModel::setAutoUpdateEnabled,
                                            onCheckUpdates = { viewModel.checkForUpdates(silentIfUpToDate = false, autoDownload = false) },
                                            onDownloadUpdate = { info -> viewModel.startUpdateDownloadAndInstall(info, installImmediately = true) },
                                            onInstallReadyApk = viewModel::installReadyUpdate,
                                            onCancelDownload = viewModel::cancelUpdateDownload,
                                            onCancelInstall = viewModel::cancelPendingInstall,
                                            onClearUpdateCache = viewModel::clearUpdateCache,
                                            onOpenInstallPermissionSettings = {
                                                runCatching { context.startActivity(viewModel.openInstallPermissionSettings()) }
                                            },
                                            onOpenReleasesBrowser = {
                                                runCatching { context.startActivity(viewModel.openReleasesInBrowser()) }
                                            },
                                            onDirectInstallApk = viewModel::launchDirectApkInstall,
                                            onUninstallOldApp = handleFingerprintGuidedUninstall
                                        )
                                    }

                                    composable<SettingsRoute>(
                                        enterTransition = { secondaryEnter() },
                                        exitTransition = { secondaryExit() },
                                        popEnterTransition = { secondaryPopEnter() },
                                        popExitTransition = { secondaryPopExit() }
                                    ) {
                                        val autoUpdateEnabled by viewModel.autoUpdateEnabled.collectAsStateWithLifecycle()
                                        val autoPhoneBackupEnabled by viewModel.autoPhoneBackupEnabled.collectAsStateWithLifecycle()
                                        val uninstallGuardStatus by viewModel.uninstallGuardStatus.collectAsStateWithLifecycle()
                                        val phonePermissions by viewModel.phonePermissions.collectAsStateWithLifecycle()
                                        val updateState by viewModel.updateState.collectAsStateWithLifecycle()
                                        val hasSafetySnapshot by viewModel.hasSafetySnapshot.collectAsStateWithLifecycle()
                                        val deletedRecords by viewModel.deletedRecords.collectAsStateWithLifecycle()
                                        val phoneStorageStatus by viewModel.phoneStorageStatus.collectAsStateWithLifecycle()
                                        val transactions by viewModel.transactions.collectAsStateWithLifecycle()
                                        val invoices by viewModel.invoices.collectAsStateWithLifecycle()
                                        val bills by viewModel.bills.collectAsStateWithLifecycle()
                                        val savingsGoals by viewModel.savingsGoals.collectAsStateWithLifecycle()
                                        val deviceTelemetry by viewModel.deviceTelemetry.collectAsStateWithLifecycle()
                                        val isOptimizingPerformance by viewModel.isOptimizingPerformance.collectAsStateWithLifecycle()
                                        val lastOptimizationReport by viewModel.lastOptimizationReport.collectAsStateWithLifecycle()
                                        val systemHealth by viewModel.systemHealth.collectAsStateWithLifecycle()
                                        val summary = tr(
                                            language,
                                            "${transactions.size} miamala · ${invoices.size} ankara · ${bills.size} bili · ${savingsGoals.size} akiba",
                                            "${transactions.size} transactions · ${invoices.size} invoices · ${bills.size} bills · ${savingsGoals.size} savings"
                                        )
                                        SettingsScreen(
                                            settings = settings,
                                            themeMode = themeMode,
                                            language = language,
                                            autoUpdateEnabled = autoUpdateEnabled,
                                            autoPhoneBackupEnabled = autoPhoneBackupEnabled,
                                            privacyMaskEnabled = privacyMaskEnabled,
                                            antiScreenCopyEnabled = antiScreenCopyEnabled,
                                            pinLockEnabled = pinLockEnabled,
                                            biometricLockEnabled = biometricLockEnabled,
                                            appBiometricStatus = appBiometricStatus,
                                            copyrightIntegrity = copyrightIntegrity,
                                            uninstallGuardStatus = uninstallGuardStatus,
                                            adbDeviceOwnerCommand = adbDeviceOwnerCommand,
                                            phonePermissions = phonePermissions,
                                            updateState = updateState,
                                            statsSummary = summary,
                                            hasSafetySnapshot = hasSafetySnapshot,
                                            deletedRecords = deletedRecords,
                                            phoneStorageStatus = phoneStorageStatus,
                                            devicePerformance = devicePerformance,
                                            deviceTelemetry = deviceTelemetry,
                                            systemHealth = systemHealth,
                                            isOptimizingPerformance = isOptimizingPerformance,
                                            lastOptimizationReport = lastOptimizationReport,
                                            onSetPerformanceMode = viewModel::setPerformanceMode,
                                            onOptimizeSystemNow = viewModel::optimizeSystemNow,
                                            onRefreshDeviceTelemetry = {
                                                viewModel.refreshDevicePerformance(includeDbProbe = false)
                                                viewModel.refreshSystemHealth()
                                            },
                                            onSetThemeMode = viewModel::setThemeMode,
                                            onSetLanguage = viewModel::setLanguage,
                                            onSetAutoUpdate = viewModel::setAutoUpdateEnabled,
                                            onSetAutoPhoneBackup = viewModel::setAutoPhoneBackupEnabled,
                                            onPickCustomBackupFolder = {
                                                viewModel.suppressAutoLockTemporarily(45_000L)
                                                runCatching { openBackupFolderLauncher.launch(null) }
                                            },
                                            onSetPrivacyMask = viewModel::setPrivacyMaskEnabled,
                                            onSetAntiScreenCopy = viewModel::setAntiScreenCopyEnabled,
                                            onCopyCopyrightCertificate = handleCopyCopyrightCertificate,
                                            onSavePin = { pin -> viewModel.setupAppPin(pin) },
                                            onDisablePin = viewModel::disableAppPin,
                                            onToggleBiometricLock = handleToggleBiometricLock,
                                            onOpenEnrollBiometric = openBiometricEnrollSettings,
                                            onLockNow = viewModel::lockAppNow,
                                            onActivateDeviceAdmin = handleActivateDeviceAdmin,
                                            onOpenAccessibilityGuard = handleOpenAccessibilityGuard,
                                            onOpenRestrictedSettingsAppInfo = handleOpenRestrictedSettingsAppInfo,
                                            onDisableUninstallProtection = handleDisableUninstallProtection,
                                            onRequestFingerprintUninstall = handleFingerprintGuidedUninstall,
                                            onOpenEnrollFingerprint = openEnrollFingerprintSettings,
                                            onCopyDeviceOwnerCommand = handleCopyDeviceOwnerCommand,
                                            onRequestManageStoragePermission = requestManageStoragePermission,
                                            onOpenAndroidSystemBackupSettings = {
                                                viewModel.suppressAutoLockTemporarily(45_000L)
                                                AndroidSystemBackupScheduler.openAndroidSystemBackupSettings(context)
                                            },
                                            onCheckUpdates = { viewModel.checkForUpdates(silentIfUpToDate = false) },
                                            onDownloadUpdate = viewModel::startUpdateDownloadAndInstall,
                                            onCancelDownloadUpdate = viewModel::cancelUpdateDownload,
                                            onOpenInstallPermissionSettings = {
                                                viewModel.suppressAutoLockTemporarily(45_000L)
                                                runCatching { context.startActivity(viewModel.openInstallPermissionSettings()) }
                                            },
                                            onOpenReleasesBrowser = {
                                                viewModel.suppressAutoLockTemporarily(45_000L)
                                                runCatching { context.startActivity(viewModel.openReleasesInBrowser()) }
                                            },
                                            onDirectInstallApk = viewModel::launchDirectApkInstall,
                                            onUninstallOldApp = handleFingerprintGuidedUninstall,
                                            onSaveSettings = viewModel::saveBusinessSettings,
                                            onExportColorExcel = viewModel::exportColorExcelReport,
                                            onExportTransactionsCsv = viewModel::exportTransactionsCsv,
                                            onExportBillsCsv = viewModel::exportBillsCsv,
                                            onExportSavingsCsv = viewModel::exportSavingsCsv,
                                            onExportMasterCsv = viewModel::exportMasterSeparatedCsv,
                                            onExportJson = viewModel::exportBackupJson,
                                            onImportJsonRequest = {
                                                viewModel.suppressAutoLockTemporarily(45_000L)
                                                openBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                            },
                                            onReconcileLedger = viewModel::reconcileLedgerNow,
                                            onSyncPhoneStorage = viewModel::syncDatabaseToPhoneStorage,
                                            onRestoreSafetySnapshot = viewModel::restoreLatestSafetySnapshot,
                                            onRestoreDeletedRecord = viewModel::restoreDeletedRecord,
                                            onDeleteTrashPermanently = viewModel::permanentlyDeleteTrashRecord,
                                            onEmptyTrash = viewModel::emptyTrash,
                                            onLoadDemoData = viewModel::loadDemoData,
                                            onClearAllData = viewModel::clearAllFinancialData
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Samsung One UI 8.5 Solid Opaque Floating Capsule Bottom Dock
                    AnimatedVisibility(
                        visible = showFloatingDock,
                        enter = if (devicePerformance.animationScale > 0.01f) {
                            slideInVertically(animationSpec = MengiMotion.spatialSpring()) { it } +
                                fadeIn(animationSpec = tween(220, easing = MengiMotion.EmphasizedDecelerate))
                        } else {
                            EnterTransition.None
                        },
                        exit = if (devicePerformance.animationScale > 0.01f) {
                            slideOutVertically(
                                animationSpec = tween(180, easing = MengiMotion.EmphasizedAccelerate)
                            ) { it } + fadeOut(
                                animationSpec = tween(150, easing = MengiMotion.EmphasizedAccelerate)
                            )
                        } else {
                            ExitTransition.None
                        },
                        modifier = Modifier.align(Alignment.BottomCenter)
                    ) {
                        OneUiFloatingNavBar(
                            tabs = PrimaryDestinations.map { dest ->
                                OneUiNavTab(
                                    label = if (language == AppLanguage.EN) dest.labelEn else dest.labelSw,
                                    icon = dest.icon,
                                    testTag = dest.tag,
                                    selected = currentDestination?.hasRoute(dest.route::class) == true,
                                    onClick = { navigateTopLevel(dest.route) }
                                )
                            }
                        )
                    }
                }
            }
        }

        if (showGlobalSearch) {
            val transactions by viewModel.transactions.collectAsStateWithLifecycle()
            val invoices by viewModel.invoices.collectAsStateWithLifecycle()
            val bills by viewModel.bills.collectAsStateWithLifecycle()
            val savingsGoals by viewModel.savingsGoals.collectAsStateWithLifecycle()
            val savingsLogs by viewModel.savingsLogs.collectAsStateWithLifecycle()
            val detectedAccountsSummary by viewModel.detectedAccountsSummary.collectAsStateWithLifecycle()
            val selectedPeriod by viewModel.selectedPeriod.collectAsStateWithLifecycle()
            val selectedPastMonthKey by viewModel.selectedPastMonthKey.collectAsStateWithLifecycle()
            GlobalSearchSheet(
                transactions = transactions,
                invoices = invoices,
                bills = bills,
                savingsGoals = savingsGoals,
                savingsLogs = savingsLogs,
                detectedAccounts = detectedAccountsSummary.accounts,
                selectedPeriod = selectedPeriod,
                selectedPastMonthKey = selectedPastMonthKey,
                currency = settings.currency.ifBlank { "TZS" },
                language = language,
                onNavigate = { route -> navigateTopLevel(route) },
                onDismiss = { showGlobalSearch = false }
            )
        }

        if (showBusinessHealthAdvisor) {
            val advisorHealth by viewModel.businessHealth.collectAsStateWithLifecycle()
            BusinessHealthDiagnosticsSheet(
                diagnostics = advisorHealth.diagnostics,
                language = language,
                masked = privacyMaskEnabled,
                onNavigateModule = { route ->
                    when (route) {
                        "transactions" -> navigateTopLevel(TransactionsRoute)
                        "wallet" -> navigateTopLevel(WalletRoute)
                        "bills" -> navigateTopLevel(BillsRoute)
                        "invoices" -> navigateTopLevel(InvoicesRoute)
                        "savings" -> navigateTopLevel(HubRoute)
                        "network_fees" -> openNetworkFees()
                        "settings" -> openSettings()
                    }
                },
                onDismiss = { showBusinessHealthAdvisor = false }
            )
        }

        if (showAutoAccountingSheet) {
            val zeroLossLedger by viewModel.zeroLossLedger.collectAsStateWithLifecycle()
            val ledgerTransactions by viewModel.transactions.collectAsStateWithLifecycle()
            val ledgerCategories by viewModel.categories.collectAsStateWithLifecycle()
            AutoAccountingSheet(
                ledger = zeroLossLedger,
                currency = settings.currency.ifBlank { "TZS" },
                language = language,
                onVerifyLedger = viewModel::reconcileLedgerNow,
                onExportColorExcel = viewModel::exportColorExcelReport,
                onDismiss = { showAutoAccountingSheet = false },
                transactions = ledgerTransactions,
                categories = ledgerCategories,
                onSaveTransaction = { updated -> viewModel.saveTransaction(updated) },
                onDeleteTransaction = viewModel::deleteTransaction
            )
        }

        if (showPartyDirectory) {
            val partyDirectory by viewModel.partyDirectory.collectAsStateWithLifecycle()
            PartyDirectorySheet(
                parties = partyDirectory,
                businessName = settings.businessName,
                currency = settings.currency.ifBlank { "TZS" },
                language = language,
                onDismiss = { showPartyDirectory = false }
            )
        }

        if (showGlobalRecoveryVault) {
            val deletedRecords by viewModel.deletedRecords.collectAsStateWithLifecycle()
            RecoveryVaultSheet(
                deletedRecords = deletedRecords,
                currency = settings.currency.ifBlank { "TZS" },
                language = language,
                onRestore = viewModel::restoreDeletedRecord,
                onDeletePermanently = viewModel::permanentlyDeleteTrashRecord,
                onEmptyVault = viewModel::emptyTrash,
                onDismiss = { showGlobalRecoveryVault = false }
            )
        }

        if (showAboutApp) {
            AboutAppSheet(
                language = language,
                copyrightIntegrity = copyrightIntegrity,
                onCopyCopyrightCertificate = handleCopyCopyrightCertificate,
                onDismiss = { showAboutApp = false }
            )
        }

        if (showBusinessProfileSheet) {
            BusinessProfileSheet(
                settings = settings,
                language = language,
                onSaveSettings = viewModel::saveBusinessSettings,
                onDismiss = { showBusinessProfileSheet = false }
            )
        }

        statementPdfPreview?.let { preview ->
            StatementPdfPreviewDialog(
                preview = preview,
                language = language,
                onSelectFormat = { newFormat, screenWidthDp ->
                    viewModel.changePreviewPdfFormat(newFormat, screenWidthDp)
                },
                onSaveToDevice = {
                    viewModel.savePreviewStatementPdfToDevice(preview)
                },
                onOpenExternal = {
                    openPdfSafely(
                        context = context,
                        safUri = Uri.EMPTY,
                        filename = preview.filename,
                        pdfBytes = preview.pdfBytes,
                        viewModel = viewModel
                    )
                },
                onSharePdf = {
                    viewModel.suppressAutoLockTemporarily(45_000L)
                    val shareIntent = viewModel.buildSharePreviewStatementIntent(preview)
                    if (shareIntent != null) {
                        val chooser = Intent.createChooser(shareIntent, null).apply {
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        val shared = runCatching { context.startActivity(chooser) }.isSuccess
                        if (!shared) viewModel.notifyNoPdfViewer()
                    } else {
                        viewModel.notifyFileError()
                    }
                },
                onPrintPdf = {
                    viewModel.suppressAutoLockTemporarily(45_000L)
                    viewModel.dismissStatementPdfPreview()
                    viewModel.printPreviewStatementPdf(context, preview)
                },
                onDismiss = viewModel::dismissStatementPdfPreview
            )
        }

        excelReportPreview?.let { preview ->
            ExcelReportPreviewDialog(
                preview = preview,
                language = language,
                onSaveToDevice = {
                    viewModel.savePreviewExcelReportToDevice(preview)
                },
                onOpenExternal = {
                    viewModel.suppressAutoLockTemporarily(45_000L)
                    val openIntent = viewModel.buildOpenPreviewExcelIntent(preview)
                    if (openIntent != null) {
                        val chooser = Intent.createChooser(openIntent, null).apply {
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        val opened = runCatching { context.startActivity(chooser) }.isSuccess
                        if (!opened) viewModel.notifyNoExcelViewer()
                    } else {
                        viewModel.notifyNoExcelViewer()
                    }
                },
                onShareExcel = {
                    viewModel.suppressAutoLockTemporarily(45_000L)
                    val shareIntent = viewModel.buildSharePreviewExcelIntent(preview)
                    if (shareIntent != null) {
                        val chooser = Intent.createChooser(shareIntent, null).apply {
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        val shared = runCatching { context.startActivity(chooser) }.isSuccess
                        if (!shared) viewModel.notifyNoExcelViewer()
                    } else {
                        viewModel.notifyFileError()
                    }
                },
                onDismiss = viewModel::dismissExcelReportPreview
            )
        }

        val pendingSharedAlertText by viewModel.pendingSharedAlertText.collectAsStateWithLifecycle()
        pendingSharedAlertText?.let { sharedText ->
            ScanAccountAlertSheet(
                initialText = sharedText,
                currency = settings.currency.ifBlank { "TZS" },
                language = language,
                onDismiss = viewModel::clearPendingSharedAlertText,
                onSaveAlerts = { rawText, alsoSync ->
                    viewModel.scanAndSaveAccountAlerts(rawText, alsoSync)
                    viewModel.clearPendingSharedAlertText()
                }
            )
        }
        }
    }
}

private class CreateDocumentWithMimeContract : ActivityResultContract<PendingFileExport, Uri?>() {
    override fun createIntent(context: Context, input: PendingFileExport): Intent {
        return Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = input.mimeType.ifBlank { "application/octet-stream" }
            putExtra(Intent.EXTRA_TITLE, input.filename)
        }
    }

    override fun parseResult(resultCode: Int, intent: Intent?): Uri? {
        return if (resultCode == Activity.RESULT_OK) intent?.data else null
    }
}

private fun openPdfSafely(
    context: Context,
    safUri: Uri,
    filename: String,
    pdfBytes: ByteArray,
    viewModel: MengiViewModel
) {
    viewModel.suppressAutoLockTemporarily(45_000L)
    // 1. Prefer FileProvider URI with guaranteed application/pdf MIME & read permission
    val fileProviderIntent = viewModel.buildViewPdfFileIntent(filename, pdfBytes)
    if (fileProviderIntent != null) {
        val opened = runCatching {
            val chooser = Intent.createChooser(fileProviderIntent, null).apply {
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(chooser)
        }.isSuccess
        if (opened) return
    }
    // 2. Fallback to the SAF URI directly with explicit application/pdf MIME (when provided)
    if (safUri != Uri.EMPTY) {
        val safIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(safUri, "application/pdf")
            clipData = ClipData.newRawUri("PDF", safUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val openedSaf = runCatching {
            val chooser = Intent.createChooser(safIntent, null).apply {
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(chooser)
        }.isSuccess
        if (openedSaf) return
    }
    viewModel.notifyNoPdfViewer()
}

private fun openSafFileSafely(
    context: Context,
    safUri: Uri,
    mimeType: String,
    onNoViewer: () -> Unit,
    suppressAutoLock: () -> Unit
) {
    if (safUri == Uri.EMPTY) {
        onNoViewer()
        return
    }
    suppressAutoLock()
    val viewIntent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(safUri, mimeType)
        clipData = ClipData.newRawUri("Report", safUri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    val opened = runCatching {
        val chooser = Intent.createChooser(viewIntent, null).apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(chooser)
    }.isSuccess
    if (!opened) onNoViewer()
}

private fun writeBytesToUri(context: Context, uri: Uri, bytes: ByteArray): Boolean {
    if (bytes.isEmpty()) return false
    return runCatching {
        val stream = context.contentResolver.openOutputStream(uri, "wt")
            ?: context.contentResolver.openOutputStream(uri)
            ?: return false
        stream.use { out ->
            out.write(bytes)
            out.flush()
        }
        true
    }.getOrDefault(false)
}

private fun readTextFromUri(context: Context, uri: Uri): String? {
    return runCatching {
        context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
    }.getOrNull()
}

@Composable
private fun UnauthorizedCloneLockScreen(
    report: CopyrightIntegrityReport,
    language: AppLanguage
) {
    val colors = LocalMengiColors.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .padding(24.dp)
            .testTag("unauthorized_clone_lock_screen"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, colors.cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Copyright,
                    contentDescription = null,
                    tint = colors.expense,
                    modifier = Modifier.size(44.dp)
                )
                Text(
                    text = tr(
                        language,
                        "Ulinzi wa Hatimiliki (Nakala Isiyo Halali)",
                        "Copyright Protection Alert"
                    ),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = report.tamperReason(language)
                        ?: CopyrightVault.prohibitionStatement(language),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = CopyrightVault.shortNotice(language),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.expense,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
