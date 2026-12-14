package tz.mengidata.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Copyright
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import tz.mengidata.app.BuildConfig
import tz.mengidata.app.data.db.BusinessSettingsEntity
import tz.mengidata.app.data.db.DeletedRecordEntity
import tz.mengidata.app.data.db.PhoneStorageStatus
import tz.mengidata.app.i18n.AppLanguage
import tz.mengidata.app.i18n.ThemeMode
import tz.mengidata.app.i18n.tr
import tz.mengidata.app.notifications.PhonePermissionsSnapshot
import tz.mengidata.app.security.AppBiometricStatus
import tz.mengidata.app.security.BiometricAvailability
import tz.mengidata.app.security.CopyrightIntegrityReport
import tz.mengidata.app.security.CopyrightVault
import tz.mengidata.app.security.UninstallGuardStatus
import tz.mengidata.app.system.DevicePerformanceProfile
import tz.mengidata.app.system.PerformanceModePreference
import tz.mengidata.app.ui.components.AnimatedCherryPulseDot
import tz.mengidata.app.ui.components.AnimatedMetricProgressBar
import tz.mengidata.app.ui.components.ConfirmActionDialog
import tz.mengidata.app.ui.components.DevicePerformanceSettingsCard
import tz.mengidata.app.ui.components.HeroArchitecturalBackdrop
import tz.mengidata.app.ui.components.MengiCard
import tz.mengidata.app.ui.components.OneUiFieldShape
import tz.mengidata.app.ui.components.OneUiScreenHeader
import tz.mengidata.app.system.DeviceHardwareSnapshot
import tz.mengidata.app.system.OptimizationReport
import tz.mengidata.app.system.SystemHealthSnapshot
import tz.mengidata.app.ui.components.OneUiSegmentedTabs
import tz.mengidata.app.ui.components.PinSetupDialog
import tz.mengidata.app.ui.components.PremiumReveal
import tz.mengidata.app.ui.components.RecoveryVaultSheet
import tz.mengidata.app.ui.components.ReportColorLegendStrip
import tz.mengidata.app.ui.components.StatusPill
import tz.mengidata.app.ui.components.TypedConfirmDangerDialog
import tz.mengidata.app.ui.components.cherryRedPartialNeonEdge
import tz.mengidata.app.ui.components.oneUiTextFieldColors
import tz.mengidata.app.ui.theme.LocalMengiColors
import tz.mengidata.app.ui.theme.LocalMengiThemeState
import tz.mengidata.app.updater.UpdateInfo
import tz.mengidata.app.updater.UpdateUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsScreen(
    settings: BusinessSettingsEntity,
    themeMode: ThemeMode,
    language: AppLanguage,
    autoUpdateEnabled: Boolean,
    autoPhoneBackupEnabled: Boolean = true,
    privacyMaskEnabled: Boolean,
    antiScreenCopyEnabled: Boolean = false,
    pinLockEnabled: Boolean,
    biometricLockEnabled: Boolean = false,
    appBiometricStatus: AppBiometricStatus = AppBiometricStatus.READY,
    copyrightIntegrity: CopyrightIntegrityReport = CopyrightIntegrityReport(),
    uninstallGuardStatus: UninstallGuardStatus = UninstallGuardStatus(),
    adbDeviceOwnerCommand: String = "",
    phonePermissions: PhonePermissionsSnapshot,
    updateState: UpdateUiState,
    statsSummary: String,
    hasSafetySnapshot: Boolean,
    deletedRecords: List<DeletedRecordEntity>,
    phoneStorageStatus: PhoneStorageStatus,
    devicePerformance: DevicePerformanceProfile = DevicePerformanceProfile.defaultBalanced(),
    deviceTelemetry: DeviceHardwareSnapshot = devicePerformance.hardware,
    systemHealth: SystemHealthSnapshot = SystemHealthSnapshot(),
    isOptimizingPerformance: Boolean = false,
    lastOptimizationReport: OptimizationReport? = null,
    onSetPerformanceMode: (PerformanceModePreference) -> Unit = {},
    onOptimizeSystemNow: () -> Unit = {},
    onRefreshDeviceTelemetry: () -> Unit = {},
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetLanguage: (AppLanguage) -> Unit,
    onSetAutoUpdate: (Boolean) -> Unit,
    onSetAutoPhoneBackup: (Boolean) -> Unit = {},
    onPickCustomBackupFolder: () -> Unit = {},
    onSetPrivacyMask: (Boolean) -> Unit,
    onSetAntiScreenCopy: (Boolean) -> Unit = {},
    onCopyCopyrightCertificate: () -> Unit = {},
    onSavePin: (String) -> Unit,
    onDisablePin: () -> Unit,
    onToggleBiometricLock: (Boolean) -> Unit = {},
    onOpenEnrollBiometric: () -> Unit = {},
    onLockNow: () -> Unit,
    onActivateDeviceAdmin: () -> Unit = {},
    onOpenAccessibilityGuard: () -> Unit = {},
    onOpenRestrictedSettingsAppInfo: () -> Unit = {},
    onDisableUninstallProtection: () -> Unit = {},
    onRequestFingerprintUninstall: () -> Unit = {},
    onOpenEnrollFingerprint: () -> Unit = {},
    onCopyDeviceOwnerCommand: () -> Unit = {},
    onRequestManageStoragePermission: () -> Unit = {},
    onOpenAndroidSystemBackupSettings: () -> Unit = {},
    onCheckUpdates: () -> Unit,
    onDownloadUpdate: (UpdateInfo) -> Unit,
    onCancelDownloadUpdate: () -> Unit = {},
    onOpenInstallPermissionSettings: () -> Unit,
    onOpenReleasesBrowser: () -> Unit,
    onDirectInstallApk: (String) -> Unit = {},
    onUninstallOldApp: () -> Unit = {},
    onSaveSettings: (BusinessSettingsEntity) -> Unit,
    onExportColorExcel: () -> Unit,
    onExportTransactionsCsv: () -> Unit,
    onExportBillsCsv: () -> Unit,
    onExportSavingsCsv: () -> Unit,
    onExportMasterCsv: () -> Unit,
    onExportJson: () -> Unit,
    onImportJsonRequest: () -> Unit,
    onReconcileLedger: () -> Unit,
    onSyncPhoneStorage: () -> Unit,
    onRestoreSafetySnapshot: () -> Unit,
    onRestoreDeletedRecord: (String) -> Unit,
    onDeleteTrashPermanently: (String) -> Unit,
    onEmptyTrash: () -> Unit,
    onLoadDemoData: () -> Unit,
    onClearAllData: () -> Unit
) {
    val colors = LocalMengiColors.current

    var showPinSetupDialog by remember { mutableStateOf(false) }
    var showRecoveryVault by remember { mutableStateOf(false) }
    var showDemoConfirm by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 920.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 48.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "header") {
                OneUiScreenHeader(
                    title = tr(language, "Mipangilio", "Settings")
                )
            }

            // 0. Flagship Jet Black Obsidian System Control Center Hero
            item(key = "settings_system_hero") {
                val healthScore = systemHealth.overallScore.coerceIn(0, 100)
                val securityActive = pinLockEnabled || biometricLockEnabled || uninstallGuardStatus.isProtected
                PremiumReveal(delayMillis = 0) {
                    Surface(
                        shape = MaterialTheme.shapes.extraLarge,
                        color = colors.heroStart,
                        border = BorderStroke(
                            1.dp,
                            if (colors.isDark) Color(0xFF2B2E38) else Color(0xFF2D303A)
                        ),
                        shadowElevation = if (colors.isDark) 0.dp else 2.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .cherryRedPartialNeonEdge(
                                cornerRadius = 34.dp,
                                isDark = colors.isDark,
                                startFraction = 0.08f,
                                endFraction = 0.40f
                            )
                            .testTag("settings_system_hero_card")
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(colors.heroStart, colors.heroMid, colors.heroEnd)
                                    )
                                )
                        ) {
                            HeroArchitecturalBackdrop(modifier = Modifier.matchParentSize())
                            Column(
                                modifier = Modifier.padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        AnimatedCherryPulseDot(size = 7.5.dp, isDark = true)
                                        Text(
                                            text = tr(language, "KITUO CHA MFUMO", "SYSTEM CONTROL CENTER"),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color(0xFFB4BAC6)
                                        )
                                    }
                                    Surface(
                                        onClick = onCheckUpdates,
                                        shape = CircleShape,
                                        color = Color(0xFF242730),
                                        contentColor = Color(0xFFF2F3F5),
                                        modifier = Modifier.testTag("settings_hero_check_update_btn")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.SystemUpdate,
                                                contentDescription = tr(language, "Kagua Toleo Jipya", "Check Updates"),
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = "v${BuildConfig.VERSION_NAME}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Bottom
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "$healthScore/100",
                                            style = MaterialTheme.typography.displaySmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color(0xFFFFFFFF)
                                        )
                                        Text(
                                            text = statsSummary.ifBlank {
                                                tr(language, "Mfumo upo imara na tayari", "System healthy & operational")
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFFA7ACB8),
                                            maxLines = 1
                                        )
                                    }
                                    StatusPill(
                                        text = if (systemHealth.dbIntegrityOk) {
                                            tr(language, "DB Imara", "DB Verified")
                                        } else {
                                            tr(language, "Kagua DB", "Check DB")
                                        },
                                        containerColor = Color(0xFF1A1D24),
                                        contentColor = if (systemHealth.dbIntegrityOk) Color(0xFFD2D8E4) else Color(0xFFC88484)
                                    )
                                }

                                AnimatedMetricProgressBar(
                                    targetFraction = healthScore / 100f,
                                    trackColor = Color(0xFF0A0B0E),
                                    fillColor = if (healthScore >= 80) Color(0xFF9EA6B8) else Color(0xFFC88484),
                                    height = 8.dp,
                                    shimmerHighlight = false
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = Color(0xFF13151A),
                                        border = BorderStroke(1.dp, Color(0xFF2A2E38)),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = tr(language, "Ulinzi", "Security"),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color(0xFF9EA4B2)
                                            )
                                            Text(
                                                text = if (securityActive) tr(language, "Imelindwa", "Shield On") else tr(language, "Wazi", "Basic"),
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = if (securityActive) Color(0xFFFFFFFF) else Color(0xFFC88484)
                                            )
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = Color(0xFF13151A),
                                        border = BorderStroke(1.dp, Color(0xFF2A2E38)),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = tr(language, "Hifadhi", "Backup"),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color(0xFF9EA4B2)
                                            )
                                            Text(
                                                text = if (autoPhoneBackupEnabled) tr(language, "Auto ON", "Auto ON") else tr(language, "Mkono", "Manual"),
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFFFFFFFF)
                                            )
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = Color(0xFF13151A),
                                        border = BorderStroke(1.dp, Color(0xFF2A2E38)),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = tr(language, "Kasi", "Engine"),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color(0xFF9EA4B2)
                                            )
                                            Text(
                                                text = "${deviceTelemetry.refreshRateHz}Hz · WAL",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFFFFFFFF)
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = onOptimizeSystemNow,
                                        enabled = !isOptimizingPerformance,
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color(0xFF4A4E5A),
                                            contentColor = Color(0xFFFFFFFF)
                                        ),
                                        modifier = Modifier
                                            .weight(1.2f)
                                            .height(48.dp)
                                            .testTag("settings_hero_optimize_btn")
                                    ) {
                                        if (isOptimizingPerformance) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp,
                                                color = Color.White
                                            )
                                        } else {
                                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(17.dp))
                                        }
                                        Spacer(Modifier.size(6.dp))
                                        Text(
                                            text = tr(language, "Boresha Mfumo", "Optimize Now"),
                                            maxLines = 1,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    FilledTonalButton(
                                        onClick = onReconcileLedger,
                                        enabled = !isOptimizingPerformance,
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.filledTonalButtonColors(
                                            containerColor = Color(0xFF1C1E24),
                                            contentColor = Color(0xFFF0F0F2)
                                        ),
                                        border = BorderStroke(1.dp, Color(0xFF2E313B)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("settings_hero_reconcile_btn")
                                    ) {
                                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.size(5.dp))
                                        Text(
                                            text = tr(language, "Kagua Salio", "Verify Ledger"),
                                            maxLines = 1,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                if (lastOptimizationReport != null) {
                                    val optTime = remember(lastOptimizationReport.completedAtMillis) {
                                        SimpleDateFormat("HH:mm:ss", Locale.getDefault())
                                            .format(Date(lastOptimizationReport.completedAtMillis))
                                    }
                                    val freedKb = (lastOptimizationReport.freedCacheBytes / 1024L).coerceAtLeast(0L)
                                    val freedLabel = if (freedKb >= 1024L) {
                                        String.format(Locale.US, "%.1f MB", freedKb / 1024.0)
                                    } else {
                                        "$freedKb KB"
                                    }
                                    val latencyStr = String.format(Locale.US, "%.1f ms", lastOptimizationReport.dbLatencyMs)
                                    val dbOk = lastOptimizationReport.dbIntegrityOk
                                    val statusBits = buildList {
                                        add(if (dbOk) "DB $latencyStr" else tr(language, "DB Kagua ($latencyStr)", "DB Check ($latencyStr)"))
                                        add("Cache $freedLabel")
                                        if (lastOptimizationReport.repairedRecordsCount > 0) {
                                            add(tr(language, "${lastOptimizationReport.repairedRecordsCount} zimesawazishwa", "${lastOptimizationReport.repairedRecordsCount} repaired"))
                                        } else {
                                            add(tr(language, "Salio & Akiba OK", "Ledger & Savings OK"))
                                        }
                                        if (lastOptimizationReport.backupSynced) {
                                            add("Backup OK")
                                        }
                                    }.joinToString(" · ")
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (dbOk) Color(0xFF15201D) else Color(0xFF261E14),
                                        border = BorderStroke(1.dp, if (dbOk) Color(0xFF2B4A41) else Color(0xFF5C4320)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("settings_hero_optimization_proof")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (dbOk) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                                                contentDescription = null,
                                                tint = if (dbOk) Color(0xFF7AA692) else Color(0xFFC4A676),
                                                modifier = Modifier.size(17.dp)
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = if (dbOk) {
                                                        tr(
                                                            language,
                                                            "Maboresho yamekamilika ($optTime)",
                                                            "System optimized ($optTime)"
                                                        )
                                                    } else {
                                                        tr(
                                                            language,
                                                            "Maboresho yamekamilika — Kagua DB ($optTime)",
                                                            "Optimization finished — Check DB ($optTime)"
                                                        )
                                                    },
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (dbOk) Color(0xFFD1FAE5) else Color(0xFFFEF3C7)
                                                )
                                                Text(
                                                    text = statusBits,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (dbOk) Color(0xFFA7F3D0) else Color(0xFFFDE68A)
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

            // 1. Appearance & Language Grouped Card
            item(key = "theme_card") {
                val themeState = LocalMengiThemeState.current

                MengiCard {
                    OneUiSettingsSectionHeader(
                        icon = Icons.Rounded.Palette,
                        iconBg = colors.limeSoft,
                        iconTint = colors.limeInk,
                        title = tr(language, "Muonekano na Lugha", "Appearance & Language")
                    )
                    Spacer(Modifier.height(14.dp))
                    val themeModes = listOf(ThemeMode.SYSTEM, ThemeMode.LIGHT, ThemeMode.DARK)
                    OneUiSegmentedTabs(
                        options = listOf(
                            tr(language, "Mfumo", "System"),
                            tr(language, "Mwanga", "Light"),
                            tr(language, "Giza", "Dark")
                        ),
                        selectedIndex = themeModes.indexOf(themeMode).coerceAtLeast(0),
                        onSelect = { onSetThemeMode(themeModes[it]) },
                        testTags = themeModes.map { "theme_mode_${it.key}" }
                    )

                    Spacer(Modifier.height(14.dp))
                    HorizontalDivider(color = colors.cardBorder)
                    Spacer(Modifier.height(12.dp))

                    // Android 12+ Material You Dynamic Color toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = tr(language, "Rangi za Mandhari", "Dynamic Color"),
                                style = MaterialTheme.typography.titleSmall
                            )
                            if (!themeState.dynamicColorSupported) {
                                Text(
                                    text = "Android 12+",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = themeState.dynamicColorEnabled && themeState.dynamicColorSupported,
                            onCheckedChange = themeState.onSetDynamicColor,
                            enabled = themeState.dynamicColorSupported,
                            modifier = Modifier.testTag("dynamic_color_switch")
                        )
                    }

                    Spacer(Modifier.height(12.dp))

                    // High Contrast Accessibility toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = tr(language, "Utofauti wa Juu", "High Contrast"),
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                        Switch(
                            checked = themeState.highContrastEnabled,
                            onCheckedChange = themeState.onSetHighContrast,
                            modifier = Modifier.testTag("high_contrast_switch")
                        )
                    }

                    Spacer(Modifier.height(14.dp))
                    HorizontalDivider(color = colors.cardBorder)
                    Spacer(Modifier.height(14.dp))

                    Text(tr(language, "Lugha ya Mfumo", "App Language"), style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(8.dp))
                    val langs = listOf(AppLanguage.SW, AppLanguage.EN)
                    OneUiSegmentedTabs(
                        options = listOf("Kiswahili", "English"),
                        selectedIndex = langs.indexOf(language).coerceAtLeast(0),
                        onSelect = { onSetLanguage(langs[it]) },
                        testTags = langs.map { "settings_lang_${it.code}" }
                    )
                }
            }

            // 1A. Live Adaptive Device Performance Engine Card
            item(key = "device_performance_card") {
                DevicePerformanceSettingsCard(
                    profile = devicePerformance,
                    telemetry = deviceTelemetry,
                    systemHealth = systemHealth,
                    isOptimizing = isOptimizingPerformance,
                    lastOptimizationReport = lastOptimizationReport,
                    language = language,
                    onSelectMode = onSetPerformanceMode,
                    onOptimizeNow = onOptimizeSystemNow,
                    onRefreshTelemetry = onRefreshDeviceTelemetry
                )
            }

            // 1B. Security & Privacy Card (Biometric Lock + PIN Lock + Balance Mask)
            item(key = "security_privacy_card") {
                val anyAppLockActive = pinLockEnabled || biometricLockEnabled
                val lockStatusLabel = when {
                    biometricLockEnabled && pinLockEnabled -> tr(language, "Biometric + PIN", "Biometric + PIN")
                    biometricLockEnabled -> tr(language, "Biometric Imewashwa", "Biometric Active")
                    pinLockEnabled -> tr(language, "PIN Imewashwa", "PIN Active")
                    else -> tr(language, "Wazi", "Unlocked")
                }
                val biometricStatusHint = when (appBiometricStatus) {
                    AppBiometricStatus.READY -> tr(language, "Tayari", "Ready")
                    AppBiometricStatus.CREDENTIAL_ONLY -> tr(language, "Kifuli cha kifaa", "Device Lock")
                    AppBiometricStatus.NONE_ENROLLED -> tr(language, "Haijasajiliwa", "Not enrolled")
                    AppBiometricStatus.UNAVAILABLE -> tr(language, "Haipatikani", "Unavailable")
                }

                MengiCard {
                    OneUiSettingsSectionHeader(
                        icon = Icons.Rounded.Lock,
                        iconBg = MaterialTheme.colorScheme.primaryContainer,
                        iconTint = MaterialTheme.colorScheme.primary,
                        title = tr(language, "Usalama na Faragha", "Security & Privacy"),
                        badge = {
                            StatusPill(
                                text = lockStatusLabel,
                                containerColor = if (anyAppLockActive) colors.incomeSoft else colors.subtleSurface,
                                contentColor = if (anyAppLockActive) colors.income else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    )

                    Spacer(Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = tr(language, "Ficha Salio", "Hide Balances"),
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.weight(1f).padding(end = 12.dp)
                        )
                        Switch(
                            checked = privacyMaskEnabled,
                            onCheckedChange = onSetPrivacyMask,
                            modifier = Modifier.testTag("privacy_mask_switch")
                        )
                    }

                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider(color = colors.cardBorder)
                    Spacer(Modifier.height(12.dp))

                    // AndroidX Biometric App Lock Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f).padding(end = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (biometricLockEnabled) colors.incomeSoft else colors.subtleSurface,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Fingerprint,
                                        contentDescription = tr(language, "Ulinzi wa Biometric", "Biometric Lock"),
                                        tint = if (biometricLockEnabled) colors.income else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = tr(language, "Biometric", "Biometric Lock"),
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = biometricStatusHint,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = biometricLockEnabled,
                            onCheckedChange = onToggleBiometricLock,
                            enabled = appBiometricStatus != AppBiometricStatus.UNAVAILABLE || biometricLockEnabled,
                            modifier = Modifier.testTag("biometric_lock_switch")
                        )
                    }

                    if (appBiometricStatus == AppBiometricStatus.NONE_ENROLLED) {
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onOpenEnrollBiometric,
                            shape = CircleShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("enroll_biometrics_btn")
                        ) {
                            Icon(Icons.Rounded.Fingerprint, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(8.dp))
                            Text(tr(language, "Sajili Alama ya Kidole / Uso kwenye Simu", "Enroll Biometrics in Android Settings"))
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider(color = colors.cardBorder)
                    Spacer(Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = tr(language, "Namba ya Siri (PIN)", "App PIN Lock"),
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.weight(1f).padding(end = 12.dp)
                        )
                        Switch(
                            checked = pinLockEnabled,
                            onCheckedChange = { enable ->
                                if (enable) {
                                    showPinSetupDialog = true
                                } else {
                                    onDisablePin()
                                }
                            },
                            modifier = Modifier.testTag("pin_lock_switch")
                        )
                    }

                    if (pinLockEnabled || biometricLockEnabled) {
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (pinLockEnabled) {
                                OutlinedButton(
                                    onClick = { showPinSetupDialog = true },
                                    shape = CircleShape,
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("change_pin_btn")
                                ) {
                                    Text(
                                        text = tr(language, "Badili Namba ya Siri", "Change PIN"),
                                        textAlign = TextAlign.Center,
                                        maxLines = 2
                                    )
                                }
                            }
                            FilledTonalButton(
                                onClick = onLockNow,
                                shape = CircleShape,
                                modifier = Modifier.weight(1f).height(48.dp).testTag("lock_app_now_btn")
                            ) {
                                Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(6.dp))
                                Text(
                                    text = tr(language, "Funga Sasa", "Lock Now"),
                                    textAlign = TextAlign.Center,
                                    maxLines = 2
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider(color = colors.cardBorder)
                    Spacer(Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = tr(language, "Zuia Screenshot", "Block Screenshots"),
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.weight(1f).padding(end = 12.dp)
                        )
                        Switch(
                            checked = antiScreenCopyEnabled,
                            onCheckedChange = onSetAntiScreenCopy,
                            modifier = Modifier.testTag("anti_screen_copy_switch")
                        )
                    }

                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider(color = colors.cardBorder)
                    Spacer(Modifier.height(12.dp))

                    // Native Android Uninstall Protection Guard (Device Admin + Accessibility Interceptor)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                            Text(
                                text = tr(language, "Ulinzi wa Kuondoa App", "Uninstall Protection"),
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = when {
                                    uninstallGuardStatus.isFullyProtected -> tr(
                                        language,
                                        "Ulinzi kamili umewashwa (Alama ya Kidole inahitajika)",
                                        "Full shield active (Fingerprint required to uninstall)"
                                    )
                                    uninstallGuardStatus.isProtected -> tr(
                                        language,
                                        "Sehemu ya ulinzi imewashwa — kamilisha hatua iliyobaki",
                                        "Partial guard active — finish remaining layer"
                                    )
                                    else -> tr(
                                        language,
                                        "Zuia mtu yeyote kufuta app bila kidole chako",
                                        "Require your Fingerprint before anyone can uninstall"
                                    )
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        StatusPill(
                            text = if (uninstallGuardStatus.isProtected) {
                                tr(language, "Imewashwa", "Active")
                            } else {
                                tr(language, "Imezimwa", "Off")
                            },
                            containerColor = if (uninstallGuardStatus.isProtected) colors.incomeSoft else colors.subtleSurface,
                            contentColor = if (uninstallGuardStatus.isProtected) colors.income else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (!uninstallGuardStatus.isDeviceAdminActive && !uninstallGuardStatus.isDeviceOwnerUninstallBlocked) {
                            FilledTonalButton(
                                onClick = onActivateDeviceAdmin,
                                shape = CircleShape,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("activate_device_admin_btn")
                            ) {
                                Icon(Icons.Rounded.Shield, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(8.dp))
                                Text(
                                    text = tr(language, "Washa Ulinzi (Device Admin)", "Enable Device Admin Guard"),
                                    maxLines = 1
                                )
                            }
                        }
                        if (!uninstallGuardStatus.isAccessibilityGuardActive && !uninstallGuardStatus.isDeviceOwnerUninstallBlocked) {
                            OutlinedButton(
                                onClick = onOpenAccessibilityGuard,
                                shape = CircleShape,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("open_accessibility_guard_btn")
                            ) {
                                Icon(Icons.Rounded.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(8.dp))
                                Text(
                                    text = tr(language, "Washa Kizuizi cha Uninstall", "Enable Uninstall Interceptor"),
                                    maxLines = 1
                                )
                            }
                        }
                        if (uninstallGuardStatus.isProtected) {
                            OutlinedButton(
                                onClick = onDisableUninstallProtection,
                                shape = CircleShape,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("disable_uninstall_guard_btn")
                            ) {
                                Icon(Icons.Rounded.Security, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(8.dp))
                                Text(
                                    text = tr(language, "Zima Ulinzi (Kwa Kidole)", "Disable Guard (Fingerprint)"),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // Copyright & Anti-Clone certificate lives cleanly inside About App to keep Settings uncluttered.

            // 2. Automatic Phone Storage Backup & Zero-Loss Vault Card
            item(key = "database_phone_storage_card") {
                val lastSyncedLabel = remember(phoneStorageStatus.lastSyncedMillis, language) {
                    if (phoneStorageStatus.lastSyncedMillis > 0L) {
                        val fmt = SimpleDateFormat("dd MMM yyyy, HH:mm:ss", Locale.getDefault())
                        fmt.format(Date(phoneStorageStatus.lastSyncedMillis))
                    } else {
                        tr(language, "Haijasawazishwa bado", "Not synced yet")
                    }
                }
                val sizeLabel = remember(phoneStorageStatus.backupSizeBytes) {
                    val kb = phoneStorageStatus.backupSizeBytes / 1024.0
                    if (kb >= 1024.0) String.format(Locale.US, "%.2f MB", kb / 1024.0)
                    else if (kb > 0.0) String.format(Locale.US, "%.1f KB", kb)
                    else "0 KB"
                }
                MengiCard {
                    OneUiSettingsSectionHeader(
                        icon = Icons.Rounded.PhoneAndroid,
                        iconBg = colors.incomeSoft,
                        iconTint = colors.income,
                        title = tr(language, "Hifadhi ya Data", "Data Backup"),
                        badge = {
                            StatusPill(
                                text = when {
                                    phoneStorageStatus.isSyncingNow -> tr(language, "Inahifadhi...", "Syncing...")
                                    autoPhoneBackupEnabled -> tr(language, "Auto ON", "Auto ON")
                                    else -> tr(language, "Mkono", "Manual")
                                },
                                containerColor = if (autoPhoneBackupEnabled || phoneStorageStatus.isSyncingNow) colors.incomeSoft else colors.subtleSurface,
                                contentColor = if (autoPhoneBackupEnabled || phoneStorageStatus.isSyncingNow) colors.income else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    )
                    Spacer(Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = tr(language, "Hifadhi Kiotomatiki", "Auto Phone Backup"),
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.weight(1f).padding(end = 12.dp)
                        )
                        Switch(
                            checked = autoPhoneBackupEnabled,
                            onCheckedChange = onSetAutoPhoneBackup,
                            modifier = Modifier.testTag("auto_phone_backup_switch")
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    // Compact Read-Only Vault Summary
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = colors.subtleSurface,
                        border = BorderStroke(1.dp, colors.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "• ${phoneStorageStatus.phoneBackupPathLabel} ($sizeLabel)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (phoneStorageStatus.hasCustomFolderBackup && phoneStorageStatus.customFolderLabel.isNotBlank()) {
                                Text(
                                    text = "• ${tr(language, "Folda Maalum", "Custom Folder")}: ${phoneStorageStatus.customFolderLabel}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.income,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Text(
                                text = "${tr(language, "Hifadhi ya mwisho", "Last auto-save")}: $lastSyncedLabel",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${tr(language, "Nakala za siku", "Daily snapshots")}: ${phoneStorageStatus.dailySnapshotCount} · ${tr(language, "Kikapu cha urejeshaji", "Recovery vault")}: ${deletedRecords.size}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = tr(
                                    language,
                                    "• Hifadhi ya ndani ya app imelindwa: wakati wa uninstall utaulizwa kama data zibaki au zifutwe",
                                    "• In-app storage vault active: uninstalling always asks whether to keep or delete data"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.income,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = if (phoneStorageStatus.storageAccessGranted) {
                                    tr(
                                        language,
                                        "• Ruhusa ya Faili Zote: Imeruhusiwa (Documents/Mengidata iko tayari)",
                                        "• All Files Access: Granted (Documents/Mengidata active)"
                                    )
                                } else {
                                    tr(
                                        language,
                                        "• Ruhusa ya Faili Zote haijawashwa — washa ili backup za simu zihifadhiwe na kurejeshwa kiotomatiki",
                                        "• All Files Access not granted — enable so phone backups save & auto-restore seamlessly"
                                    )
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (phoneStorageStatus.storageAccessGranted) colors.income else colors.warning,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (!phoneStorageStatus.storageAccessGranted) {
                            FilledTonalButton(
                                onClick = onRequestManageStoragePermission,
                                shape = CircleShape,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("grant_all_files_access_btn")
                            ) {
                                Icon(Icons.Rounded.Storage, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(8.dp))
                                Text(
                                    text = tr(
                                        language,
                                        "Ruhusu Hifadhi ya Faili Zote",
                                        "Allow All Files Access"
                                    ),
                                    maxLines = 1
                                )
                            }
                        }

                        Button(
                            onClick = onSyncPhoneStorage,
                            shape = CircleShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("sync_phone_storage_btn")
                        ) {
                            Icon(Icons.Rounded.PhoneAndroid, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(8.dp))
                            Text(
                                text = tr(
                                    language,
                                    "Hifadhi Sasa",
                                    "Sync Backup Now"
                                ),
                                maxLines = 1
                            )
                        }

                        OutlinedButton(
                            onClick = onPickCustomBackupFolder,
                            shape = CircleShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("pick_backup_folder_btn")
                        ) {
                            Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(8.dp))
                            Text(
                                text = if (phoneStorageStatus.hasCustomFolderBackup) {
                                    tr(language, "Badili Folda", "Change Folder")
                                } else {
                                    tr(language, "Chagua Folda", "Pick Backup Folder")
                                },
                                maxLines = 1
                            )
                        }

                        FilledTonalButton(
                            onClick = { showRecoveryVault = true },
                            shape = CircleShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("open_recovery_vault_btn")
                        ) {
                            Icon(Icons.Rounded.RestoreFromTrash, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(8.dp))
                            Text(
                                text = tr(
                                    language,
                                    "Kikapu cha Urejeshaji (${deletedRecords.size})",
                                    "Recovery Vault (${deletedRecords.size})"
                                ),
                                maxLines = 1
                            )
                        }

                        OutlinedButton(
                            onClick = onRestoreSafetySnapshot,
                            shape = CircleShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("restore_phone_storage_btn")
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(8.dp))
                            Text(
                                text = tr(language, "Rejesha Hifadhi", "Restore Backup"),
                                maxLines = 1
                            )
                        }

                        OutlinedButton(
                            onClick = onRequestFingerprintUninstall,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.55f)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("safe_uninstall_choice_btn")
                        ) {
                            Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(8.dp))
                            Text(
                                text = tr(
                                    language,
                                    "Ondoa App (Chagua Data Zibaki / Zifutwe)",
                                    "Uninstall App (Keep or Delete Data)"
                                ),
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // 4B. Reports & Zero-Loss Backups
            item(key = "backup_card") {
                MengiCard {
                    OneUiSettingsSectionHeader(
                        icon = Icons.Rounded.Storage,
                        iconBg = colors.warningSoft,
                        iconTint = colors.warning,
                        title = tr(language, "Ripoti (Excel/CSV) & Hifadhi", "Reports (Excel/CSV) & Backups"),
                        subtitle = statsSummary
                    )
                    Spacer(Modifier.height(12.dp))

                    ReportColorLegendStrip(language = language)
                    Spacer(Modifier.height(12.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onExportColorExcel,
                            shape = CircleShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("export_color_excel_btn")
                        ) {
                            Icon(Icons.Rounded.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(8.dp))
                            Text(
                                text = tr(language, "Ripoti ya Excel (.xlsx)", "Excel Report (.xlsx)"),
                                textAlign = TextAlign.Center,
                                maxLines = 2
                            )
                        }

                        Text(
                            text = "CSV",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                onClick = onExportTransactionsCsv,
                                shape = CircleShape,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("export_txns_only_csv_btn")
                            ) {
                                Text(
                                    text = tr(language, "Miamala (.csv)", "Transactions (.csv)"),
                                    textAlign = TextAlign.Center,
                                    maxLines = 2
                                )
                            }
                            FilledTonalButton(
                                onClick = onExportBillsCsv,
                                shape = CircleShape,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("export_bills_only_csv_btn")
                            ) {
                                Text(
                                    text = tr(language, "Bili (.csv)", "Bills (.csv)"),
                                    textAlign = TextAlign.Center,
                                    maxLines = 2
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                onClick = onExportSavingsCsv,
                                shape = CircleShape,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("export_savings_only_csv_btn")
                            ) {
                                Text(
                                    text = tr(language, "Akiba (.csv)", "Savings (.csv)"),
                                    textAlign = TextAlign.Center,
                                    maxLines = 2
                                )
                            }
                            OutlinedButton(
                                onClick = onExportMasterCsv,
                                shape = CircleShape,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("export_master_csv_btn")
                            ) {
                                Text(
                                    text = tr(language, "CSV Kamili", "Full CSV"),
                                    textAlign = TextAlign.Center,
                                    maxLines = 2
                                )
                            }
                        }

                        HorizontalDivider(color = colors.cardBorder, modifier = Modifier.padding(vertical = 4.dp))

                        if (hasSafetySnapshot) {
                            OutlinedButton(
                                onClick = onRestoreSafetySnapshot,
                                shape = CircleShape,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("restore_auto_snapshot_btn")
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(8.dp))
                                Text(tr(language, "Rejesha Hifadhi ya Usalama", "Restore Local Auto-Snapshot"))
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onExportJson,
                                shape = CircleShape,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("export_json_backup_btn")
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(4.dp))
                                Text(
                                    text = tr(language, "Nakala (.json)", "Backup (.json)"),
                                    textAlign = TextAlign.Center,
                                    maxLines = 2
                                )
                            }
                            OutlinedButton(
                                onClick = onImportJsonRequest,
                                shape = CircleShape,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("import_json_backup_btn")
                            ) {
                                Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(4.dp))
                                Text(
                                    text = tr(language, "Rejesha (.json)", "Restore (.json)"),
                                    textAlign = TextAlign.Center,
                                    maxLines = 2
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    HorizontalDivider(color = colors.cardBorder)
                    Spacer(Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showDemoConfirm = true },
                            shape = CircleShape,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(6.dp))
                            Text(
                                text = tr(language, "Data ya Mfano", "Sample Data"),
                                textAlign = TextAlign.Center,
                                maxLines = 2
                            )
                        }
                        Button(
                            onClick = { showClearConfirm = true },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = MaterialTheme.colorScheme.onError
                            ),
                            modifier = Modifier.weight(1f).testTag("clear_all_data_btn")
                        ) {
                            Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(6.dp))
                            Text(
                                text = tr(language, "Futa Data", "Clear Data"),
                                textAlign = TextAlign.Center,
                                maxLines = 2
                            )
                        }
                    }
                }
            }
        }
    }

    if (showPinSetupDialog) {
        PinSetupDialog(
            language = language,
            isChangingExisting = pinLockEnabled,
            onDismiss = { showPinSetupDialog = false },
            onSavePin = { pin ->
                onSavePin(pin)
                showPinSetupDialog = false
            }
        )
    }

    if (showDemoConfirm) {
        ConfirmActionDialog(
            title = tr(language, "Pakia data ya mfano?", "Load sample business data?"),
            message = tr(language, "Data za sasa zitabadilishwa na miamala, ankara, bili na akiba ya mfano.", "Current records will be replaced with sample business data."),
            confirmLabel = tr(language, "Pakia", "Load"),
            cancelLabel = tr(language, "Ghairi", "Cancel"),
            onConfirm = { onLoadDemoData(); showDemoConfirm = false },
            onDismiss = { showDemoConfirm = false }
        )
    }

    if (showRecoveryVault) {
        RecoveryVaultSheet(
            deletedRecords = deletedRecords,
            currency = settings.currency.ifBlank { "TZS" },
            language = language,
            onRestore = onRestoreDeletedRecord,
            onDeletePermanently = onDeleteTrashPermanently,
            onEmptyVault = onEmptyTrash,
            onDismiss = { showRecoveryVault = false }
        )
    }

    if (showClearConfirm) {
        TypedConfirmDangerDialog(
            title = tr(language, "Futa data zote?", "Clear all financial data?"),
            message = tr(
                language,
                "Miamala, ankara, bili na akiba zote za sasa zitaondolewa. Nakala ya dharura itahifadhiwa kwenye hifadhi ya simu kabla ya kufuta.",
                "All current transactions, invoices, bills, and savings will be cleared. An emergency backup will be saved to phone storage first."
            ),
            requiredKeyword = tr(language, "FUTA", "DELETE"),
            confirmLabel = tr(language, "Futa Yote", "Clear All"),
            cancelLabel = tr(language, "Ghairi", "Cancel"),
            language = language,
            onConfirm = {
                onClearAllData()
                showClearConfirm = false
            },
            onDismiss = { showClearConfirm = false }
        )
    }
}

@Composable
private fun OneUiSettingsSectionHeader(
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    title: String,
    subtitle: String = "",
    badge: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.titleMedium)
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        if (badge != null) {
            Spacer(Modifier.size(8.dp))
            badge()
        }
    }
}

@Composable
private fun UpdateStatusBanner(
    containerColor: Color,
    contentColor: Color,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = containerColor,
        contentColor = contentColor,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            content()
        }
    }
}
