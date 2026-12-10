package tz.mengidata.app.security

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import tz.mengidata.app.MengiApplication
import tz.mengidata.app.data.prefs.AppPreferences
import tz.mengidata.app.data.repository.FinanceRepository
import tz.mengidata.app.i18n.AppLanguage
import tz.mengidata.app.i18n.tr
import tz.mengidata.app.ui.theme.LocalMengiColors
import tz.mengidata.app.ui.theme.MengidataTheme
import java.util.Locale

private enum class UninstallStep {
    FINGERPRINT,
    DATA_CHOICE,
    CONFIRM_DELETE_ALL,
    PROCESSING
}

/**
 * Full-screen Uninstall Guard & Mandatory Data-Preservation Choice Activity.
 *
 * 1. Verifies owner Fingerprint whenever Uninstall Protection is active.
 * 2. ALWAYS asks the user before uninstalling:
 *    - "Uninstall App Only (Keep All Data)": flushes SQLite WAL & saves fresh vault backups
 *      so both Android's native `hasFragileUserData` storage and `Documents/Mengidata` keep
 *      100% of records intact for future reinstall.
 *    - "Delete App & All Data Permanently": requires explicit confirmation, wipes internal DB
 *      plus internal/external vault backups cleanly, then opens Android's uninstall dialog.
 */
class UninstallAuthActivity : ComponentActivity() {

    private var currentStep by mutableStateOf(UninstallStep.FINGERPRINT)
    private var statusMessage by mutableStateOf<String?>(null)
    private var processingMessage by mutableStateOf("")
    private var vaultSummary by mutableStateOf<FinanceRepository.UninstallVaultSummary?>(null)
    private var promptLaunched = false
    private var launchedFromInApp = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        UninstallGuardSession.setAuthActivityVisible(true)

        val prefs = AppPreferences(this)
        val language = prefs.language.value
        val themeMode = prefs.themeMode.value
        val dynamicColor = prefs.dynamicColorEnabled.value
        val highContrast = prefs.highContrastEnabled.value
        val triggerMode = intent?.getStringExtra(EXTRA_TRIGGER_MODE) ?: TRIGGER_UNINSTALL
        val skipFingerprint = intent?.getBooleanExtra(EXTRA_SKIP_FINGERPRINT, false) == true
        launchedFromInApp = intent?.getBooleanExtra(EXTRA_FROM_IN_APP, false) == true

        if (triggerMode == TRIGGER_UNINSTALL && skipFingerprint) {
            currentStep = UninstallStep.DATA_CHOICE
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                when (currentStep) {
                    UninstallStep.CONFIRM_DELETE_ALL -> currentStep = UninstallStep.DATA_CHOICE
                    UninstallStep.PROCESSING -> Unit
                    else -> cancelAndExit()
                }
            }
        })

        setContent {
            MengidataTheme(
                themeMode = themeMode,
                dynamicColorEnabled = dynamicColor,
                highContrastEnabled = highContrast
            ) {
                val colors = LocalMengiColors.current

                LaunchedEffect(Unit) {
                    val repo = MengiApplication.fromOrNull(this@UninstallAuthActivity)?.repository
                    if (repo != null) {
                        vaultSummary = repo.getUninstallVaultSummary()
                    }
                    if (currentStep == UninstallStep.FINGERPRINT && !promptLaunched) {
                        promptLaunched = true
                        delay(160L)
                        triggerAndroidSystemFingerprint(language, triggerMode)
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.background,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                            .verticalScroll(rememberScrollState())
                            .padding(20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(28.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, colors.cardBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 420.dp)
                        ) {
                            AnimatedContent(
                                targetState = currentStep,
                                transitionSpec = { fadeIn() togetherWith fadeOut() },
                                label = "uninstall_step_transition"
                            ) { step ->
                                when (step) {
                                    UninstallStep.FINGERPRINT -> {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(24.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Surface(
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.primaryContainer,
                                                modifier = Modifier.size(68.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Fingerprint,
                                                        contentDescription = tr(language, "Alama ya kidole", "Fingerprint"),
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(36.dp)
                                                    )
                                                }
                                            }

                                            Surface(
                                                shape = CircleShape,
                                                color = colors.incomeSoft
                                            ) {
                                                Box(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = tr(language, "ULINZI WA ANDROID SYSTEM", "ANDROID SYSTEM GUARD"),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = colors.income
                                                    )
                                                }
                                            }

                                            Text(
                                                text = if (triggerMode == TRIGGER_UNINSTALL) {
                                                    tr(language, "Thibitisha Alama ya Kidole Ku-Uninstall", "Verify Fingerprint to Uninstall")
                                                } else {
                                                    tr(language, "Ulinzi wa VaultLedger Umelindwa", "VaultLedger Protection Locked")
                                                },
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                textAlign = TextAlign.Center
                                            )

                                            Text(
                                                text = statusMessage ?: tr(
                                                    language,
                                                    "Weka alama yako ya kidole (Fingerprint) ili kuchagua kama data zibaki au zifutwe wakati wa kuondoa app.",
                                                    "Scan your Fingerprint to choose whether to keep or delete your data before uninstalling."
                                                ),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                textAlign = TextAlign.Center
                                            )

                                            Spacer(Modifier.height(4.dp))

                                            Button(
                                                onClick = { triggerAndroidSystemFingerprint(language, triggerMode) },
                                                shape = CircleShape,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(48.dp)
                                                    .testTag("uninstall_auth_scan_btn")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Fingerprint,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(Modifier.size(8.dp))
                                                Text(tr(language, "Weka Kidole Sasa", "Scan Fingerprint"))
                                            }

                                            OutlinedButton(
                                                onClick = { cancelAndExit() },
                                                shape = CircleShape,
                                                border = BorderStroke(1.dp, colors.cardBorder),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(48.dp)
                                                    .testTag("uninstall_auth_cancel_btn")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Shield,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(Modifier.size(6.dp))
                                                Text(tr(language, "Ghairi & Linda App", "Cancel & Keep Protected"))
                                            }
                                        }
                                    }

                                    UninstallStep.DATA_CHOICE -> {
                                        val summary = vaultSummary
                                        val sizeLabel = formatBytes(summary?.totalBytes ?: 0L)
                                        val countLabel = summary?.realRecordCount ?: 0
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(22.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Surface(
                                                shape = CircleShape,
                                                color = colors.incomeSoft,
                                                modifier = Modifier.size(62.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Storage,
                                                        contentDescription = tr(language, "Hifadhi ya App", "App Storage"),
                                                        tint = colors.income,
                                                        modifier = Modifier.size(32.dp)
                                                    )
                                                }
                                            }

                                            Surface(
                                                shape = CircleShape,
                                                color = colors.subtleSurface,
                                                border = BorderStroke(1.dp, colors.cardBorder)
                                            ) {
                                                Text(
                                                    text = tr(
                                                        language,
                                                        "Hifadhi ya App: $countLabel rekodi · $sizeLabel",
                                                        "App Storage Vault: $countLabel records · $sizeLabel"
                                                    ),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                                )
                                            }

                                            Text(
                                                text = tr(
                                                    language,
                                                    "Unataka Kufuta App Pekee au na Data Zote?",
                                                    "Uninstall App Only or Delete All Data?"
                                                ),
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                textAlign = TextAlign.Center
                                            )

                                            Text(
                                                text = tr(
                                                    language,
                                                    "Chagua jinsi data zako za ndani ya app na backup zishughulikiwe kabla ya kuondoa VaultLedger.",
                                                    "Choose how your in-app storage and phone backups should be handled before uninstalling VaultLedger."
                                                ),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                textAlign = TextAlign.Center
                                            )

                                            // Option 1: Keep Data & Uninstall App Only (Recommended)
                                            Surface(
                                                shape = RoundedCornerShape(20.dp),
                                                color = colors.incomeSoft.copy(alpha = 0.55f),
                                                border = BorderStroke(1.dp, colors.income.copy(alpha = 0.4f)),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(14.dp),
                                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Save,
                                                            contentDescription = null,
                                                            tint = colors.income,
                                                            modifier = Modifier.size(20.dp)
                                                        )
                                                        Text(
                                                            text = tr(
                                                                language,
                                                                "Data Zibaki — Futa App Pekee",
                                                                "Keep All Data — Uninstall App Only"
                                                            ),
                                                            style = MaterialTheme.typography.titleSmall,
                                                            fontWeight = FontWeight.Bold,
                                                            color = MaterialTheme.colorScheme.onSurface
                                                        )
                                                    }
                                                    Text(
                                                        text = tr(
                                                            language,
                                                            "Miamala, bili, ankara na akiba zote zinahifadhiwa salama kwenye hifadhi ya app na Documents/Mengidata. Kwenye kidirisha cha Android weka tiki kwenye \"Keep app data\" ili ukisakinisha tena zirudi zote.",
                                                            "All transactions, bills, invoices & savings are saved safely in app storage and Documents/Mengidata. Tick \"Keep app data\" on Android's next dialog so everything restores automatically on reinstall."
                                                        ),
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                    Button(
                                                        onClick = { proceedUninstallKeepingData(language) },
                                                        shape = CircleShape,
                                                        colors = ButtonDefaults.buttonColors(
                                                            containerColor = colors.income,
                                                            contentColor = MaterialTheme.colorScheme.onPrimary
                                                        ),
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .height(48.dp)
                                                            .testTag("uninstall_keep_data_btn")
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Save,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                        Spacer(Modifier.size(8.dp))
                                                        Text(
                                                            tr(language, "Weka Data & Ondoa App", "Keep Data & Uninstall"),
                                                            fontWeight = FontWeight.SemiBold
                                                        )
                                                    }
                                                }
                                            }

                                            // Option 2: Delete App AND All Data
                                            Surface(
                                                shape = RoundedCornerShape(20.dp),
                                                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f),
                                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(14.dp),
                                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.DeleteForever,
                                                            contentDescription = null,
                                                            tint = MaterialTheme.colorScheme.error,
                                                            modifier = Modifier.size(20.dp)
                                                        )
                                                        Text(
                                                            text = tr(
                                                                language,
                                                                "Futa App na Data Zote Kabisa",
                                                                "Delete App & All Data Permanently"
                                                            ),
                                                            style = MaterialTheme.typography.titleSmall,
                                                            fontWeight = FontWeight.Bold,
                                                            color = MaterialTheme.colorScheme.error
                                                        )
                                                    }
                                                    Text(
                                                        text = tr(
                                                            language,
                                                            "Inafuta kabisa hifadhi ya ndani ya app NA backup zote kwenye simu. Hakuna data itakayobaki.",
                                                            "Permanently wipes internal app storage AND all phone backup files. No data will remain."
                                                        ),
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                    OutlinedButton(
                                                        onClick = { currentStep = UninstallStep.CONFIRM_DELETE_ALL },
                                                        shape = CircleShape,
                                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                                                        colors = ButtonDefaults.outlinedButtonColors(
                                                            contentColor = MaterialTheme.colorScheme.error
                                                        ),
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .height(48.dp)
                                                            .testTag("uninstall_delete_all_btn")
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.DeleteForever,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                        Spacer(Modifier.size(8.dp))
                                                        Text(
                                                            tr(language, "Futa App na Data Zote", "Delete App & All Data"),
                                                            fontWeight = FontWeight.SemiBold
                                                        )
                                                    }
                                                }
                                            }

                                            OutlinedButton(
                                                onClick = { cancelAndExit() },
                                                shape = CircleShape,
                                                border = BorderStroke(1.dp, colors.cardBorder),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(48.dp)
                                                    .testTag("uninstall_cancel_keep_app_btn")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Shield,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(Modifier.size(6.dp))
                                                Text(tr(language, "Ghairi — Usifute App", "Cancel — Keep App"))
                                            }
                                        }
                                    }

                                    UninstallStep.CONFIRM_DELETE_ALL -> {
                                        val countLabel = vaultSummary?.realRecordCount ?: 0
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(24.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Surface(
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.errorContainer,
                                                modifier = Modifier.size(64.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.WarningAmber,
                                                        contentDescription = tr(language, "Onyo", "Warning"),
                                                        tint = MaterialTheme.colorScheme.error,
                                                        modifier = Modifier.size(34.dp)
                                                    )
                                                }
                                            }

                                            Text(
                                                text = tr(
                                                    language,
                                                    "Thibitisha Kufuta Data Zote?",
                                                    "Confirm Deleting All Data?"
                                                ),
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.error,
                                                textAlign = TextAlign.Center
                                            )

                                            Text(
                                                text = tr(
                                                    language,
                                                    "Hatua hii itafuta kabisa rekodi zako zote ($countLabel) pamoja na nakala za backup kwenye simu na kisha kufuta app. Hatua hii haiwezi kurudishwa nyuma.",
                                                    "This will permanently erase all $countLabel records plus every backup on phone storage and then uninstall the app. This cannot be undone."
                                                ),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                textAlign = TextAlign.Center
                                            )

                                            Spacer(Modifier.height(4.dp))

                                            Button(
                                                onClick = { proceedUninstallDeletingAllData(language) },
                                                shape = CircleShape,
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = MaterialTheme.colorScheme.error,
                                                    contentColor = MaterialTheme.colorScheme.onError
                                                ),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(48.dp)
                                                    .testTag("uninstall_confirm_delete_all_btn")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.DeleteForever,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(Modifier.size(8.dp))
                                                Text(
                                                    tr(language, "Ndiyo, Futa App na Data Zote", "Yes, Delete App & All Data"),
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }

                                            OutlinedButton(
                                                onClick = { currentStep = UninstallStep.DATA_CHOICE },
                                                shape = CircleShape,
                                                border = BorderStroke(1.dp, colors.cardBorder),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(48.dp)
                                                    .testTag("uninstall_back_to_choice_btn")
                                            ) {
                                                Text(tr(language, "Rudi Nyuma", "Go Back"))
                                            }
                                        }
                                    }

                                    UninstallStep.PROCESSING -> {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(28.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(16.dp)
                                        ) {
                                            CircularProgressIndicator(
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(44.dp)
                                            )
                                            Text(
                                                text = processingMessage.ifBlank {
                                                    tr(language, "Inaandaa kuondoa app...", "Preparing uninstall...")
                                                },
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private fun triggerAndroidSystemFingerprint(language: AppLanguage, triggerMode: String) {
        UninstallProtectionManager.authenticateFingerprint(
            context = this,
            title = tr(language, "Ulinzi wa VaultLedger", "VaultLedger Uninstall Guard"),
            subtitle = tr(language, "Thibitisha Alama ya Kidole (Android System)", "Verify Fingerprint (Android System)"),
            description = if (triggerMode == TRIGGER_UNINSTALL) {
                tr(
                    language,
                    "Weka kidole chako ili kuendelea na kuchagua kama data zibaki au zifutwe.",
                    "Scan your Fingerprint to choose whether to keep or delete your data before uninstalling."
                )
            } else {
                tr(
                    language,
                    "Weka kidole chako ili kufungua mipangilio ya ulinzi wa VaultLedger.",
                    "Scan your Fingerprint to modify VaultLedger protection settings."
                )
            },
            cancelLabel = tr(language, "Ghairi", "Cancel"),
            allowCredentialFallbackIfNoBiometric = true,
            onSuccess = {
                UninstallGuardSession.grantTemporaryUnlock(60_000L)
                if (triggerMode == TRIGGER_UNINSTALL) {
                    // Always present the explicit Keep-Data vs Delete-All choice before uninstalling!
                    currentStep = UninstallStep.DATA_CHOICE
                } else {
                    finish()
                }
            },
            onFailure = { reason ->
                if (reason == "CANCELLED") {
                    cancelAndExit()
                } else {
                    statusMessage = tr(
                        language,
                        "Alama ya kidole haikuthibitishwa ($reason). Bonyeza 'Weka Kidole Sasa' kujaribu tena.",
                        "Fingerprint not verified ($reason). Tap 'Scan Fingerprint' to retry."
                    )
                }
            }
        )
    }

    private fun proceedUninstallKeepingData(language: AppLanguage) {
        processingMessage = tr(
            language,
            "Inahifadhi data zote salama kwenye hifadhi ya app na simu...",
            "Securing all data in app storage & phone vault..."
        )
        currentStep = UninstallStep.PROCESSING
        lifecycleScope.launch {
            val repo = MengiApplication.fromOrNull(this@UninstallAuthActivity)?.repository
            repo?.prepareKeepDataBeforeUninstall()
            releaseProtectionAndLaunchAndroidUninstall()
        }
    }

    private fun proceedUninstallDeletingAllData(language: AppLanguage) {
        processingMessage = tr(
            language,
            "Inafuta data zote na nakala za backup kabla ya kuondoa app...",
            "Wiping all app data and backups before uninstall..."
        )
        currentStep = UninstallStep.PROCESSING
        lifecycleScope.launch {
            val repo = MengiApplication.fromOrNull(this@UninstallAuthActivity)?.repository
            repo?.wipeAllDataBeforeUninstall()
            releaseProtectionAndLaunchAndroidUninstall()
        }
    }

    private suspend fun releaseProtectionAndLaunchAndroidUninstall() {
        UninstallGuardSession.grantTemporaryUnlock(60_000L)
        UninstallProtectionManager.releaseProtectionAfterFingerprint(
            context = this@UninstallAuthActivity,
            clearDeviceOwnerForUninstall = true
        )
        repeat(10) {
            if (!UninstallProtectionManager.isDeviceAdminActive(this@UninstallAuthActivity) &&
                !UninstallProtectionManager.isDeviceOwnerUninstallBlocked(this@UninstallAuthActivity)
            ) {
                return@repeat
            }
            delay(120L)
        }
        runCatching {
            startActivity(UninstallProtectionManager.buildUninstallSelfIntent(this@UninstallAuthActivity))
        }
        finish()
    }

    private fun cancelAndExit() {
        if (!launchedFromInApp) {
            val homeIntent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_HOME)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            runCatching { startActivity(homeIntent) }
        }
        finish()
    }

    private fun formatBytes(bytes: Long): String {
        val kb = bytes / 1024.0
        return when {
            kb >= 1024.0 -> String.format(Locale.US, "%.2f MB", kb / 1024.0)
            kb > 0.0 -> String.format(Locale.US, "%.1f KB", kb)
            else -> "0 KB"
        }
    }

    override fun onDestroy() {
        UninstallGuardSession.setAuthActivityVisible(false)
        super.onDestroy()
    }

    companion object {
        const val EXTRA_TRIGGER_MODE = "extra_trigger_mode"
        const val EXTRA_SKIP_FINGERPRINT = "extra_skip_fingerprint"
        const val EXTRA_FROM_IN_APP = "extra_from_in_app"
        const val TRIGGER_UNINSTALL = "uninstall"
        const val TRIGGER_SETTINGS_GUARD = "settings_guard"
    }
}
