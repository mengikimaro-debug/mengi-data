package tz.mengidata.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemColors
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import tz.mengidata.app.BuildConfig
import tz.mengidata.app.R
import tz.mengidata.app.i18n.AppLanguage
import tz.mengidata.app.i18n.tr
import tz.mengidata.app.system.DevicePerformanceProfile
import tz.mengidata.app.ui.theme.LocalMengiColors
import tz.mengidata.app.updater.AppUpdateManager
import tz.mengidata.app.updater.UpdateInfo
import tz.mengidata.app.updater.UpdateUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Clean, native One UI 8.5 NavigationDrawerItem placed directly above Settings in the Sidebar.
 * Tapping it navigates directly to the dedicated full-screen Software Update screen (`UpdateScreen`).
 */
@Composable
fun SidebarUpdateNavItem(
    language: AppLanguage,
    updateState: UpdateUiState,
    selected: Boolean,
    itemColors: NavigationDrawerItemColors = NavigationDrawerItemDefaults.colors(),
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalMengiColors.current

    val isAvailable = updateState is UpdateUiState.Available
    val isReady = updateState is UpdateUiState.ReadyToInstall
    val isDownloading = updateState is UpdateUiState.Downloading
    val isCheckingOrVerifying = updateState is UpdateUiState.Checking || updateState is UpdateUiState.Verifying
    val isPermissionOrError = updateState is UpdateUiState.PermissionRequired || updateState is UpdateUiState.Error

    val pillBg = when {
        isAvailable || isReady || isDownloading || updateState is UpdateUiState.UpToDate -> colors.incomeSoft
        isPermissionOrError -> colors.warningSoft
        else -> MaterialTheme.colorScheme.primaryContainer
    }
    val pillFg = when {
        isAvailable || isReady || isDownloading || updateState is UpdateUiState.UpToDate -> colors.income
        isPermissionOrError -> colors.warning
        else -> MaterialTheme.colorScheme.primary
    }

    val pillText = when (updateState) {
        is UpdateUiState.Available -> "v${updateState.info.version}"
        is UpdateUiState.ReadyToInstall -> tr(language, "Sakinisha", "Ready")
        is UpdateUiState.Downloading -> "${updateState.progressPercent}%"
        is UpdateUiState.Verifying -> "SHA"
        is UpdateUiState.Installing -> "APK"
        is UpdateUiState.PermissionRequired -> "!"
        is UpdateUiState.Error -> "!"
        else -> "v${BuildConfig.VERSION_NAME}"
    }

    NavigationDrawerItem(
        label = {
            Text(
                text = tr(language, "Masasisho ya App", "Software Update"),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = if (selected || isAvailable || isReady || isDownloading) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        selected = selected,
        onClick = onClick,
        icon = {
            Icon(
                imageVector = when (updateState) {
                    is UpdateUiState.Available -> Icons.Rounded.CloudDownload
                    is UpdateUiState.ReadyToInstall -> Icons.Rounded.InstallMobile
                    is UpdateUiState.Downloading -> Icons.Rounded.Bolt
                    else -> Icons.Rounded.SystemUpdate
                },
                contentDescription = tr(language, "Masasisho ya App", "Software Update")
            )
        },
        badge = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                if (isAvailable || isReady || isDownloading) {
                    PulsingStatusDot(
                        color = colors.income,
                        size = 6.dp
                    )
                }
                Surface(
                    color = pillBg,
                    shape = CircleShape
                ) {
                    if (isCheckingOrVerifying) {
                        Box(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = pillFg,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    } else {
                        Text(
                            text = pillText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = pillFg,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        },
        shape = RoundedCornerShape(16.dp),
        colors = itemColors,
        modifier = modifier
            .padding(vertical = 2.dp)
            .testTag("drawer_update_item")
    )
}

/**
 * Clean, spacious Samsung One UI 8.5 / Google Pixel System Update full-screen experience (`UpdateScreen`).
 * Features a 4-step animated update pipeline stepper, zero-wait ReadyToInstall flow, HTTP Range resume
 * indicator, formatted bullet release notes, Last Checked history, Zero-Loss Backup assurance, and cache cleanup.
 */
@Composable
fun UpdateScreen(
    language: AppLanguage,
    autoUpdateEnabled: Boolean,
    updateState: UpdateUiState,
    devicePerformance: DevicePerformanceProfile,
    onSetAutoUpdate: (Boolean) -> Unit,
    onCheckUpdates: () -> Unit,
    onDownloadUpdate: (UpdateInfo) -> Unit,
    onCancelDownload: () -> Unit,
    onOpenInstallPermissionSettings: () -> Unit,
    onOpenReleasesBrowser: () -> Unit,
    onDirectInstallApk: (String) -> Unit,
    onUninstallOldApp: () -> Unit,
    modifier: Modifier = Modifier,
    lastCheckedMs: Long = 0L,
    onInstallReadyApk: (UpdateInfo, String) -> Unit = { _, path -> onDirectInstallApk(path) },
    onCancelInstall: () -> Unit = onCancelDownload,
    onClearUpdateCache: (() -> Unit)? = null
) {
    val colors = LocalMengiColors.current

    val targetVersion: String? = when (updateState) {
        is UpdateUiState.Available -> updateState.info.version
        is UpdateUiState.PermissionRequired -> updateState.info.version
        is UpdateUiState.Downloading -> updateState.info.version
        is UpdateUiState.Verifying -> updateState.info.version
        is UpdateUiState.ReadyToInstall -> updateState.info.version
        is UpdateUiState.Installing -> updateState.info.version
        is UpdateUiState.Success -> updateState.version
        else -> null
    }

    val activeInfo: UpdateInfo? = when (updateState) {
        is UpdateUiState.Available -> updateState.info
        is UpdateUiState.Downloading -> updateState.info
        is UpdateUiState.Verifying -> updateState.info
        is UpdateUiState.ReadyToInstall -> updateState.info
        is UpdateUiState.Installing -> updateState.info
        is UpdateUiState.PermissionRequired -> updateState.info
        is UpdateUiState.Error -> updateState.retryInfo
        else -> null
    }

    val pipelineStep: Int = when (updateState) {
        is UpdateUiState.Checking -> 0
        is UpdateUiState.Downloading -> 1
        is UpdateUiState.Verifying -> 2
        is UpdateUiState.ReadyToInstall, is UpdateUiState.Installing -> 3
        is UpdateUiState.Success -> 4
        else -> -1
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize()
                .testTag("full_update_screen"),
            contentPadding = PaddingValues(
                start = 18.dp,
                end = 18.dp,
                top = 12.dp,
                bottom = 44.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Signature One UI 8.5 Centered System Update Hero Stage
            item {
                MengiCard(contentPadding = 24.dp) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        val isNewReady = updateState is UpdateUiState.Available ||
                            updateState is UpdateUiState.Downloading ||
                            updateState is UpdateUiState.ReadyToInstall ||
                            updateState is UpdateUiState.Success
                        val isErrorOrPerm = updateState is UpdateUiState.Error || updateState is UpdateUiState.PermissionRequired

                        // Top Status Pill
                        Surface(
                            shape = CircleShape,
                            color = when {
                                isNewReady -> colors.incomeSoft
                                isErrorOrPerm -> colors.warningSoft
                                else -> MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            border = BorderStroke(
                                1.dp,
                                when {
                                    isNewReady -> colors.income.copy(alpha = 0.35f)
                                    isErrorOrPerm -> colors.warning.copy(alpha = 0.35f)
                                    else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                                }
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (isNewReady || updateState is UpdateUiState.Checking || updateState is UpdateUiState.Verifying || updateState is UpdateUiState.Installing) {
                                    PulsingStatusDot(
                                        color = if (isNewReady) colors.income else MaterialTheme.colorScheme.primary,
                                        size = 7.dp
                                    )
                                }
                                Text(
                                    text = when (updateState) {
                                        is UpdateUiState.Available -> tr(language, "TOLEO JIPYA LINAPATIKANA", "NEW UPDATE AVAILABLE")
                                        is UpdateUiState.ReadyToInstall -> tr(language, "IMEPAKULIWA — TAYARI KUSAKINISHA", "DOWNLOADED — READY TO INSTALL")
                                        is UpdateUiState.Downloading -> tr(language, "INAPAKUA SASISHO", "DOWNLOADING UPDATE")
                                        is UpdateUiState.Checking -> tr(language, "INAKAGUA GITHUB...", "CHECKING FOR UPDATES...")
                                        is UpdateUiState.Verifying -> tr(language, "INATHIBITISHA SHA-256", "VERIFYING INTEGRITY")
                                        is UpdateUiState.Installing -> tr(language, "INASAKINISHA APK", "INSTALLING UPDATE")
                                        is UpdateUiState.PermissionRequired -> tr(language, "RUHUSA INAHITAJIKA", "PERMISSION REQUIRED")
                                        is UpdateUiState.Error -> tr(language, "ILANI YA SASISHO", "UPDATE NOTICE")
                                        is UpdateUiState.Success -> tr(language, "IMESAKINISHWA KIKAMILIFU", "UPDATE COMPLETED")
                                        else -> tr(language, "TOLEO RASMI LA GITHUB", "OFFICIAL RELEASE CHANNEL")
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = when {
                                        isNewReady -> colors.income
                                        isErrorOrPerm -> colors.warning
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }

                        Spacer(Modifier.height(20.dp))

                        // Centered App Squircle Emblem with Floating Status Badge
                        Box(contentAlignment = Alignment.BottomEnd) {
                            Surface(
                                shape = RoundedCornerShape(28.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                shadowElevation = 4.dp,
                                modifier = Modifier.size(92.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.mengidata_oneui_icon_1795525888393),
                                    contentDescription = "VaultLedger",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            Surface(
                                shape = CircleShape,
                                color = when {
                                    isNewReady -> colors.income
                                    isErrorOrPerm -> colors.warning
                                    else -> MaterialTheme.colorScheme.primary
                                },
                                border = BorderStroke(2.5.dp, MaterialTheme.colorScheme.surface),
                                modifier = Modifier.size(32.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (updateState is UpdateUiState.Checking ||
                                        updateState is UpdateUiState.Verifying ||
                                        updateState is UpdateUiState.Installing
                                    ) {
                                        CircularProgressIndicator(
                                            strokeWidth = 2.2.dp,
                                            color = Color.White,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    } else {
                                        Icon(
                                            imageVector = when (updateState) {
                                                is UpdateUiState.Available -> Icons.Rounded.CloudDownload
                                                is UpdateUiState.ReadyToInstall -> Icons.Rounded.InstallMobile
                                                is UpdateUiState.Downloading -> Icons.Rounded.Bolt
                                                is UpdateUiState.Error -> Icons.Rounded.ErrorOutline
                                                is UpdateUiState.PermissionRequired -> Icons.Rounded.Security
                                                else -> Icons.Rounded.CheckCircle
                                            },
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(16.dp))

                        // Bold Expressive Title
                        val mainHeadline = when (updateState) {
                            is UpdateUiState.Available -> tr(
                                language,
                                "VaultLedger v${updateState.info.version} Inapatikana",
                                "VaultLedger v${updateState.info.version} Available"
                            )
                            is UpdateUiState.ReadyToInstall -> tr(
                                language,
                                "v${updateState.info.version} Ipo Tayari Kusakinishwa",
                                "v${updateState.info.version} Ready to Install"
                            )
                            is UpdateUiState.Downloading -> tr(
                                language,
                                "Inapakua v${updateState.info.version} (${updateState.progressPercent}%)",
                                "Downloading v${updateState.info.version} (${updateState.progressPercent}%)"
                            )
                            is UpdateUiState.Checking -> tr(
                                language,
                                "Inatafuta Toleo Jipya...",
                                "Checking for Updates..."
                            )
                            is UpdateUiState.Verifying -> tr(
                                language,
                                "Inathibitisha Usalama wa APK...",
                                "Verifying APK Signature..."
                            )
                            is UpdateUiState.Installing -> tr(
                                language,
                                "Kamilisha Usakinishaji",
                                "Complete Installation"
                            )
                            is UpdateUiState.PermissionRequired -> tr(
                                language,
                                "Ruhusu Usakinishaji wa App",
                                "Allow App Installation"
                            )
                            is UpdateUiState.Error -> tr(
                                language,
                                "Usakinishaji Haujakamilika",
                                "Update Interrupted"
                            )
                            is UpdateUiState.Success -> tr(
                                language,
                                "Imesakinishwa Kikamilifu!",
                                "Successfully Updated!"
                            )
                            else -> tr(
                                language,
                                "App Yako Iko Kwenye Toleo Jipya",
                                "Your App Is Up to Date"
                            )
                        }

                        Text(
                            text = mainHeadline,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )

                        Spacer(Modifier.height(8.dp))

                        // Version Transition Pill Row
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh
                            ) {
                                Text(
                                    text = tr(
                                        language,
                                        "Toleo v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                                        "Version v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})"
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                )
                            }

                            if (targetVersion != null && targetVersion != BuildConfig.VERSION_NAME) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    tint = colors.income,
                                    modifier = Modifier.size(16.dp)
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = colors.incomeSoft
                                ) {
                                    Text(
                                        text = "v$targetVersion",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.income,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }

                        // 4-Step Animated Update Pipeline Stepper
                        AnimatedVisibility(
                            visible = pipelineStep >= 0,
                            enter = fadeIn(tween(220)) + expandVertically(),
                            exit = fadeOut(tween(180)) + shrinkVertically()
                        ) {
                            Column {
                                Spacer(Modifier.height(16.dp))
                                UpdatePipelineStepper(
                                    activeStep = pipelineStep,
                                    language = language
                                )
                            }
                        }

                        val descriptionText = when (updateState) {
                            is UpdateUiState.Available -> buildString {
                                if (updateState.info.expectedSizeBytes > 0L) {
                                    append(formatCompactSize(updateState.info.expectedSizeBytes))
                                }
                                val dateTag = updateState.info.publishedAt.take(10)
                                if (dateTag.length == 10) {
                                    if (isNotEmpty()) append(" · ")
                                    append(dateTag)
                                }
                            }
                            is UpdateUiState.ReadyToInstall -> tr(
                                language,
                                "APK imepakuliwa na kuthibitishwa saini yake. Data zako zote ziko salama.",
                                "APK downloaded and signature-verified. All your data is safely backed up."
                            )
                            is UpdateUiState.Downloading -> {
                                val done = formatCompactSize(updateState.downloadedBytes)
                                val total = if (updateState.totalBytes > 0L) formatCompactSize(updateState.totalBytes) else "..."
                                "$done / $total · ${formatCompactSpeed(updateState.speedBytesPerSec)} · ETA ${formatCompactEta(updateState.etaSeconds)}"
                            }
                            is UpdateUiState.Installing -> tr(
                                language,
                                "Bonyeza 'Install / Update' kwenye dirisha la Android. Kama halijatokea, bonyeza kitufe hapa chini.",
                                "Tap 'Install / Update' on the Android prompt. If it didn't appear, tap below."
                            )
                            is UpdateUiState.PermissionRequired -> tr(
                                language,
                                if (updateState.isApkDownloaded) {
                                    "APK tayari imepakuliwa! Ruhusu 'Install unknown apps' kwa VaultLedger ili ikamilishe."
                                } else {
                                    "Ruhusu 'Install unknown apps' kwa VaultLedger."
                                },
                                if (updateState.isApkDownloaded) {
                                    "APK is already downloaded! Allow 'Install unknown apps' for VaultLedger to finish."
                                } else {
                                    "Allow 'Install unknown apps' for VaultLedger."
                                }
                            )
                            is UpdateUiState.Error -> updateState.message
                            else -> ""
                        }

                        if (descriptionText.isNotBlank()) {
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = descriptionText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            )
                        }

                        Spacer(Modifier.height(22.dp))

                        // Dynamic Action Area
                        AnimatedContent(
                            targetState = updateState,
                            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                            label = "clean_update_action"
                        ) { state ->
                            when (state) {
                                is UpdateUiState.Available -> {
                                    Button(
                                        onClick = { onDownloadUpdate(state.info) },
                                        shape = CircleShape,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = colors.income,
                                            contentColor = if (colors.isDark) Color(0xFF0A0F1A) else Color.White
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(54.dp)
                                            .testTag("download_update_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CloudDownload,
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = tr(
                                                language,
                                                "Pakua na Sakinisha Sasa",
                                                "Download and Install Now"
                                            ),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                is UpdateUiState.ReadyToInstall -> {
                                    Button(
                                        onClick = { onInstallReadyApk(state.info, state.apkPath) },
                                        shape = CircleShape,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = colors.income,
                                            contentColor = if (colors.isDark) Color(0xFF0A0F1A) else Color.White
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(54.dp)
                                            .testTag("install_ready_update_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.InstallMobile,
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = tr(
                                                language,
                                                "Sakinisha Sasa (Imepakuliwa)",
                                                "Install Now (Downloaded)"
                                            ),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                is UpdateUiState.Downloading -> {
                                    val animatedProgress by animateFloatAsState(
                                        targetValue = (state.progressPercent / 100f).coerceIn(0.02f, 1f),
                                        animationSpec = tween(180, easing = FastOutSlowInEasing),
                                        label = "clean_dl_progress"
                                    )
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        if (state.isResumed) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.Center
                                            ) {
                                                StatusPill(
                                                    text = tr(language, "Inaendelea palipoishia (Resumed)", "Resuming partial download"),
                                                    containerColor = colors.incomeSoft,
                                                    contentColor = colors.income
                                                )
                                            }
                                        }

                                        LinearProgressIndicator(
                                            progress = { animatedProgress },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(10.dp)
                                                .clip(CircleShape),
                                            color = colors.income,
                                            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                            strokeCap = StrokeCap.Round
                                        )

                                        // Clean 3-column live download metrics pill row
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            CleanMetricPill(
                                                label = tr(language, "Kasi", "Speed"),
                                                value = formatCompactSpeed(state.speedBytesPerSec),
                                                accent = colors.income,
                                                modifier = Modifier.weight(1f)
                                            )
                                            CleanMetricPill(
                                                label = tr(language, "Mkondo", "Streams"),
                                                value = if (state.activeStreams > 1) "${state.activeStreams}× NIO" else "1× Resume",
                                                accent = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.weight(1f)
                                            )
                                            CleanMetricPill(
                                                label = tr(language, "Muda", "ETA"),
                                                value = formatCompactEta(state.etaSeconds),
                                                accent = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }

                                        OutlinedButton(
                                            onClick = onCancelDownload,
                                            shape = CircleShape,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .testTag("cancel_update_download_btn")
                                        ) {
                                            Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = tr(language, "Sitisha Upakuaji", "Cancel Download"),
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }

                                is UpdateUiState.Installing -> {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        LinearProgressIndicator(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(8.dp)
                                                .clip(CircleShape),
                                            color = colors.income,
                                            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                            strokeCap = StrokeCap.Round
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Button(
                                                onClick = {
                                                    val path = state.apkPath
                                                    if (!path.isNullOrBlank()) {
                                                        onDirectInstallApk(path)
                                                    } else {
                                                        onDownloadUpdate(state.info)
                                                    }
                                                },
                                                shape = CircleShape,
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = colors.income,
                                                    contentColor = if (colors.isDark) Color(0xFF0A0F1A) else Color.White
                                                ),
                                                modifier = Modifier
                                                    .weight(1.4f)
                                                    .height(50.dp)
                                                    .testTag("reopen_installer_btn")
                                            ) {
                                                Icon(Icons.Rounded.InstallMobile, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text(
                                                    text = tr(language, "Fungua Kisakinishi", "Open Installer"),
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            OutlinedButton(
                                                onClick = onCancelInstall,
                                                shape = CircleShape,
                                                modifier = Modifier
                                                    .weight(0.9f)
                                                    .height(50.dp)
                                                    .testTag("cancel_install_btn")
                                            ) {
                                                Text(
                                                    text = tr(language, "Ghairi", "Cancel"),
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }

                                is UpdateUiState.Checking,
                                is UpdateUiState.Verifying -> {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        LinearProgressIndicator(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(7.dp)
                                                .clip(CircleShape),
                                            strokeCap = StrokeCap.Round
                                        )
                                        OutlinedButton(
                                            onClick = onCancelDownload,
                                            shape = CircleShape,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .testTag("cancel_update_check_btn")
                                        ) {
                                            Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = tr(language, "Ghairi", "Cancel"),
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }

                                is UpdateUiState.PermissionRequired -> {
                                    Button(
                                        onClick = onOpenInstallPermissionSettings,
                                        shape = CircleShape,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(52.dp)
                                            .testTag("allow_install_permission_btn")
                                    ) {
                                        Icon(Icons.Rounded.Security, contentDescription = null, modifier = Modifier.size(19.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = tr(language, "Fungua Ruhusa ya Usakinishaji", "Allow Install Permission"),
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                is UpdateUiState.Error -> {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        if (state.isSignatureConflict) {
                                            OutlinedButton(
                                                onClick = onUninstallOldApp,
                                                shape = CircleShape,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(50.dp)
                                            ) {
                                                Text(
                                                    text = tr(language, "Futa la Zamani", "Uninstall Old"),
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1
                                                )
                                            }
                                        } else {
                                            Button(
                                                onClick = {
                                                    val retry = state.retryInfo
                                                    if (retry != null) onDownloadUpdate(retry) else onCheckUpdates()
                                                },
                                                shape = CircleShape,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(50.dp)
                                                    .testTag("retry_update_btn")
                                            ) {
                                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text(
                                                    text = tr(language, "Jaribu Tena", "Try Again"),
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1
                                                )
                                            }
                                        }

                                        if (!state.cachedApkPath.isNullOrBlank()) {
                                            FilledTonalButton(
                                                onClick = { onDirectInstallApk(state.cachedApkPath) },
                                                shape = CircleShape,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(50.dp)
                                            ) {
                                                Text(
                                                    text = tr(language, "Sakinisha APK", "Install APK"),
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }

                                else -> {
                                    Button(
                                        onClick = onCheckUpdates,
                                        shape = CircleShape,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(54.dp)
                                            .testTag("check_updates_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Refresh,
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = tr(language, "Angalia Masasisho Sasa", "Check for Updates"),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2. Formatted Release Notes Card (with clean circular bullet items + publish date)
            val remoteNotesBody = activeInfo?.releaseNotes?.trim()?.takeIf { it.isNotBlank() }
            if (remoteNotesBody != null && activeInfo != null) {
                item {
                    val formattedBullets = remember(remoteNotesBody) {
                        AppUpdateManager.formatReleaseNotesLines(remoteNotesBody)
                    }
                    MengiCard(contentPadding = 20.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = colors.income,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = tr(
                                        language,
                                        "Maboresho v${activeInfo.version}",
                                        "What's New in v${activeInfo.version}"
                                    ),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                val publishedDate = activeInfo.publishedAt.take(10)
                                if (publishedDate.length == 10) {
                                    StatusPill(
                                        text = publishedDate,
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (activeInfo.expectedSizeBytes > 0L) {
                                    StatusPill(
                                        text = formatCompactSize(activeInfo.expectedSizeBytes),
                                        containerColor = colors.incomeSoft,
                                        contentColor = colors.income
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (formattedBullets.isNotEmpty()) {
                                    formattedBullets.forEach { point ->
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .padding(top = 7.dp)
                                                    .size(6.dp)
                                                    .clip(CircleShape)
                                                    .background(colors.income)
                                            )
                                            Text(
                                                text = point,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                } else {
                                    Text(
                                        text = remoteNotesBody,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Clean One UI 8.5 Grouped Update Settings, Safety & Maintenance Card
            item {
                MengiCard(contentPadding = 20.dp) {
                    // Row 1: Auto-Download Updates Switch (non-intrusive background download)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = tr(language, "Pakua Masasisho Kiotomatiki", "Auto-Download Updates"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = tr(
                                    language,
                                    "Hupakua kimyakimya na kukuarifu usakinishe ukipenda.",
                                    "Downloads quietly in background and prompts when ready."
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = autoUpdateEnabled,
                            onCheckedChange = onSetAutoUpdate,
                            modifier = Modifier.testTag("auto_update_switch")
                        )
                    }

                    Spacer(Modifier.height(14.dp))
                    HorizontalDivider(color = colors.cardBorder)
                    Spacer(Modifier.height(14.dp))

                    // Row 2: Last Checked Timestamp
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = tr(language, "Ukaguzi wa Mwisho", "Last Checked"),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = formatLastCheckedLabel(lastCheckedMs, language),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(Modifier.height(12.dp))

                    // Row 3: Zero-Loss Auto-Backup Safety Guarantee
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = colors.incomeSoft.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = colors.income,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = tr(
                                    language,
                                    "Hifadhi Salama: Data zako huhifadhiwa kiotomatiki kabla ya kila sasisho.",
                                    "Zero-Loss Safety: Your records are automatically backed up before every update."
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    HorizontalDivider(color = colors.cardBorder)
                    Spacer(Modifier.height(14.dp))

                    // Row 4: Clear Update Cache (when wired)
                    if (onClearUpdateCache != null) {
                        Surface(
                            onClick = onClearUpdateCache,
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("clear_update_cache_btn")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteSweep,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = tr(language, "Safisha Cache ya Masasisho", "Clear Update Cache"),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.CloudDone,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                    }

                    // Row 5: Official GitHub Releases Page Link
                    Surface(
                        onClick = onOpenReleasesBrowser,
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.VerifiedUser,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "GitHub Releases",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UpdatePipelineStepper(
    activeStep: Int,
    language: AppLanguage
) {
    val colors = LocalMengiColors.current
    val steps = listOf(
        tr(language, "Kagua", "Check"),
        tr(language, "Pakua", "Download"),
        tr(language, "Thibitisha", "Verify"),
        tr(language, "Sakinisha", "Install")
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        steps.forEachIndexed { index, label ->
            val isCompleted = activeStep > index
            val isCurrent = activeStep == index
            val nodeColor = when {
                isCompleted -> colors.income
                isCurrent -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.surfaceContainerHighest
            }
            val textColor = when {
                isCompleted -> colors.income
                isCurrent -> MaterialTheme.colorScheme.onSurface
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(nodeColor),
                    contentAlignment = Alignment.Center
                ) {
                    if (isCompleted) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(13.dp)
                        )
                    } else {
                        Text(
                            text = "${index + 1}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isCurrent) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (isCurrent || isCompleted) FontWeight.Bold else FontWeight.Normal,
                    color = textColor,
                    maxLines = 1
                )
            }

            if (index < steps.lastIndex) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(bottom = 16.dp, start = 4.dp, end = 4.dp)
                        .height(2.dp)
                        .clip(CircleShape)
                        .background(
                            if (activeStep > index) colors.income
                            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        )
                )
            }
        }
    }
}

@Composable
private fun CleanMetricPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun formatLastCheckedLabel(timestampMs: Long, language: AppLanguage): String {
    if (timestampMs <= 0L) {
        return tr(language, "Bado haijakaguliwa", "Never checked")
    }
    val deltaMs = (System.currentTimeMillis() - timestampMs).coerceAtLeast(0L)
    val mins = deltaMs / 60_000L
    val hours = deltaMs / 3_600_000L
    return when {
        mins < 1L -> tr(language, "Sasa hivi", "Just now")
        mins < 60L -> tr(language, "Dakika $mins zilizopita", "${mins}m ago")
        hours < 24L -> tr(language, "Saa $hours zilizopita", "${hours}h ago")
        else -> SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()).format(Date(timestampMs))
    }
}

private fun formatCompactSize(bytes: Long): String {
    if (bytes <= 0L) return "0 MB"
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1.0) String.format(Locale.US, "%.1f MB", mb)
    else String.format(Locale.US, "%.0f KB", bytes / 1024.0)
}

private fun formatCompactSpeed(bytesPerSec: Long): String {
    if (bytesPerSec <= 0L) return "0 MB/s"
    val mb = bytesPerSec / (1024.0 * 1024.0)
    return if (mb >= 1.0) String.format(Locale.US, "%.1f MB/s", mb)
    else String.format(Locale.US, "%.0f KB/s", bytesPerSec / 1024.0)
}

private fun formatCompactEta(seconds: Long): String {
    if (seconds <= 0L) return "--"
    val mins = seconds / 60L
    val rem = seconds % 60L
    return if (mins > 0L) "${mins}m ${rem}s" else "${rem}s"
}

