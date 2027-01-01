package tz.mengidata.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import tz.mengidata.app.data.export.ExcelCellStyle
import tz.mengidata.app.data.export.ExcelExecutiveSummary
import tz.mengidata.app.data.export.ExcelRowModel
import tz.mengidata.app.data.export.ExcelSheetModel
import tz.mengidata.app.i18n.AppLanguage
import tz.mengidata.app.i18n.FormatUtils
import tz.mengidata.app.i18n.tr
import tz.mengidata.app.ui.theme.ExpressiveDisplayFamily
import tz.mengidata.app.ui.theme.LocalMengiColors
import java.io.File

data class ExcelReportPreviewState(
    val filename: String,
    val mimeType: String,
    val xlsxBytes: ByteArray,
    val cachedFile: File,
    val sheets: List<ExcelSheetModel>,
    val fileSizeKb: Int,
    val executiveSummary: ExcelExecutiveSummary? = null
)

private object ExcelEditorialTokens {
    val ObsidianDark = Color(0xFF0A0B0D)
    val SlateNavy = Color(0xFF1B1E25)
    val ObsidianMid = Color(0xFF14161B)
    val BronzeAccent = Color(0xFF454A56)
    val BronzeSoftInk = Color(0xFFD8DCE4)
    val BronzeTintBg = Color(0xFFECEEF2)
    val IvoryPaper = Color(0xFFFFFFFF)
    val WarmAlabaster = Color(0xFFFFFFFF)
    val WarmCanvas = Color(0xFFF6F7F9)
    val LedgerBorder = Color(0xFFD5D8E0)
    val TotalsRowBg = Color(0xFFECEEF2)
    val InkPrimary = Color(0xFF0A0B0E)
    val InkMuted = Color(0xFF4A4E59)
}

/**
 * Full-screen executive spreadsheet viewer & exporter for VaultLedger's genuine 6-tab .xlsx workbook.
 * Features an inviting Private-Bank Obsidian + Champagne Bronze + Warm Alabaster layout:
 * - Tab 0 (Summary): Executive KPI cards, net worth monolith, color guide, zero-loss verification seal.
 * - Tabs 1..5 (Data Sheets): Clean framed ledger tables with alternating alabaster rows, semantic left
 *   accent markers, tonal pills, clear scroll cues, and unclipped tabular currency figures.
 */
@Composable
fun ExcelReportPreviewDialog(
    preview: ExcelReportPreviewState,
    language: AppLanguage,
    onSaveToDevice: () -> Unit,
    onOpenExternal: () -> Unit,
    onShareExcel: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalMengiColors.current
    var selectedTabIndex by remember(preview.filename) { mutableIntStateOf(0) }
    val activeSheet = preview.sheets.getOrNull(selectedTabIndex) ?: preview.sheets.firstOrNull()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Surface(
            color = if (colors.isDark) MaterialTheme.colorScheme.background else ExcelEditorialTokens.WarmCanvas,
            modifier = Modifier
                .fillMaxSize()
                .testTag("excel_report_preview_dialog")
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Executive Obsidian-Indigo Header with Champagne Bronze Strip
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    ExcelEditorialTokens.ObsidianDark,
                                    ExcelEditorialTokens.ObsidianMid,
                                    ExcelEditorialTokens.SlateNavy
                                )
                            )
                        )
                        .statusBarsPadding()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color(0xFF28374B),
                                border = BorderStroke(1.dp, ExcelEditorialTokens.BronzeAccent.copy(alpha = 0.65f)),
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.TableChart,
                                        contentDescription = null,
                                        tint = ExcelEditorialTokens.BronzeSoftInk,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tr(language, "Ripoti Kuu ya Excel", "Executive Excel Report"),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = ExpressiveDisplayFamily
                                    ),
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "XLSX · ${preview.sheets.size} ${tr(language, "Kurasa", "Sheets")} · ${preview.fileSizeKb} KB",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ExcelEditorialTokens.BronzeSoftInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("excel_report_close_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = tr(language, "Funga", "Close"),
                                tint = Color.White
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.5.dp)
                            .background(ExcelEditorialTokens.BronzeAccent)
                    )
                }

                // Refined Worksheet Navigation Strip with Icons & Entry Counts
                Surface(
                    color = if (colors.isDark) MaterialTheme.colorScheme.surface else ExcelEditorialTokens.WarmAlabaster,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(preview.sheets) { idx, sheet ->
                            val selected = idx == selectedTabIndex
                            val tabIcon = sheetTabIcon(idx)
                            val dataCount = remember(sheet, idx) {
                                if (idx == 0) null else countDataRows(sheet)
                            }
                            val accent = Color(sheet.accentHex)
                            val interaction = remember { MutableInteractionSource() }
                            val perf = tz.mengidata.app.system.LocalDevicePerformance.current
                            val animMs = perf.scaledDuration(170)
                            val tabBg by animateColorAsState(
                                targetValue = when {
                                    selected -> ExcelEditorialTokens.ObsidianDark
                                    colors.isDark -> MaterialTheme.colorScheme.surfaceContainerHigh
                                    else -> ExcelEditorialTokens.IvoryPaper
                                },
                                animationSpec = if (perf.animationScale <= 0.01f) snap() else tween(animMs),
                                label = "excel_tab_bg"
                            )

                            Surface(
                                onClick = { selectedTabIndex = idx },
                                interactionSource = interaction,
                                shape = CircleShape,
                                color = tabBg,
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) {
                                        ExcelEditorialTokens.BronzeAccent
                                    } else if (colors.isDark) {
                                        colors.cardBorder
                                    } else {
                                        ExcelEditorialTokens.LedgerBorder
                                    }
                                ),
                                shadowElevation = if (selected) 3.dp else 0.dp,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .height(42.dp)
                                    .luxuryPressScale(interaction, pressedScale = 0.95f)
                                    .luxurySpecularTopEdge(21.dp, if (selected) 0.24f else 0.08f)
                                    .testTag("excel_sheet_tab_$idx")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(horizontal = 13.dp)
                                ) {
                                    Icon(
                                        imageVector = tabIcon,
                                        contentDescription = null,
                                        tint = if (selected) ExcelEditorialTokens.BronzeSoftInk else accent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = sheet.name,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                        color = if (selected) {
                                            Color.White
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                        maxLines = 1
                                    )
                                    if (dataCount != null) {
                                        Surface(
                                            shape = CircleShape,
                                            color = if (selected) {
                                                ExcelEditorialTokens.BronzeAccent.copy(alpha = 0.25f)
                                            } else {
                                                accent.copy(alpha = 0.12f)
                                            }
                                        ) {
                                            Text(
                                                text = "$dataCount",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (selected) ExcelEditorialTokens.BronzeSoftInk else accent,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(
                    color = if (colors.isDark) colors.cardBorder else ExcelEditorialTokens.LedgerBorder
                )

                // Body Area
                val perf = tz.mengidata.app.system.LocalDevicePerformance.current
                AnimatedContent(
                    targetState = selectedTabIndex,
                    transitionSpec = { MengiMotion.luxuryTabContentTransform(perf.animationScale) },
                    label = "excel_sheet_body",
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) { tabIdx ->
                    val sheetForTab = preview.sheets.getOrNull(tabIdx) ?: preview.sheets.firstOrNull()
                    if (tabIdx == 0 && preview.executiveSummary != null) {
                        ExecutiveSummaryTabContent(
                            summary = preview.executiveSummary,
                            filename = preview.filename,
                            language = language
                        )
                    } else if (sheetForTab == null || sheetForTab.rows.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = tr(language, "Hakuna data kwenye ukurasa huu.", "No rows in this worksheet."),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        FramedLedgerSheetView(
                            sheet = sheetForTab,
                            sheetIndex = tabIdx,
                            language = language
                        )
                    }
                }

                HorizontalDivider(
                    color = if (colors.isDark) colors.cardBorder else ExcelEditorialTokens.LedgerBorder
                )

                // Crisp Bottom Action Dock
                var savedToPhone by remember(preview.filename) { mutableStateOf(false) }
                Surface(
                    color = if (colors.isDark) MaterialTheme.colorScheme.surface else ExcelEditorialTokens.IvoryPaper,
                    tonalElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (savedToPhone) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = colors.incomeSoft,
                                border = BorderStroke(1.dp, colors.income.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("excel_report_saved_banner")
                            ) {
                                Text(
                                    text = tr(
                                        language,
                                        "✓ Ripoti ya Excel (.xlsx) imehifadhiwa kwenye Simu (Documents/Mengidata/Ripoti & Download/Mengidata)",
                                        "✓ Excel (.xlsx) saved to Phone (Documents/Mengidata/Ripoti & Download/Mengidata)"
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.income,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    savedToPhone = true
                                    onSaveToDevice()
                                },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ExcelEditorialTokens.ObsidianDark,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("excel_report_save_btn")
                            ) {
                                Icon(
                                    Icons.Rounded.Download,
                                    contentDescription = null,
                                    tint = ExcelEditorialTokens.BronzeSoftInk,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (savedToPhone) {
                                        tr(language, "✓ Imehifadhiwa (.xlsx)", "✓ Saved (.xlsx)")
                                    } else {
                                        tr(language, "Hifadhi (.xlsx)", "Save (.xlsx)")
                                    },
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }

                            FilledTonalButton(
                                onClick = onShareExcel,
                                shape = CircleShape,
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = if (colors.isDark) {
                                        MaterialTheme.colorScheme.secondaryContainer
                                    } else {
                                        ExcelEditorialTokens.BronzeTintBg
                                    },
                                    contentColor = if (colors.isDark) {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    } else {
                                        ExcelEditorialTokens.InkPrimary
                                    }
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("excel_report_share_btn")
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = tr(language, "Tuma Excel", "Share Excel"),
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = onOpenExternal,
                            shape = CircleShape,
                            border = BorderStroke(
                                1.dp,
                                if (colors.isDark) colors.cardBorder else ExcelEditorialTokens.LedgerBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("excel_report_open_external_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = tr(language, "Fungua Kwenye Excel / Google Sheets", "Open in Excel / Sheets"),
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExecutiveSummaryTabContent(
    summary: ExcelExecutiveSummary,
    filename: String,
    language: AppLanguage
) {
    val colors = LocalMengiColors.current
    val cur = summary.currency

    val cardSurface = if (colors.isDark) MaterialTheme.colorScheme.surface else ExcelEditorialTokens.IvoryPaper
    val cardBorder = if (colors.isDark) colors.cardBorder else ExcelEditorialTokens.LedgerBorder

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Identity & Zero-Loss Verification Banner
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = cardSurface,
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = summary.businessName,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = ExpressiveDisplayFamily
                                ),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            val metaLine = buildString {
                                if (summary.ownerName.isNotBlank()) {
                                    append(summary.ownerName)
                                    append("  ·  ")
                                }
                                append(summary.date)
                                append("  ·  ")
                                append(cur)
                            }
                            Text(
                                text = metaLine,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Surface(
                            shape = CircleShape,
                            color = Color(ExcelCellStyle.MONEY_IN.fillHex),
                            border = BorderStroke(1.dp, Color(ExcelCellStyle.MONEY_IN.accentHex).copy(alpha = 0.25f))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.VerifiedUser,
                                    contentDescription = null,
                                    tint = Color(ExcelCellStyle.MONEY_IN.textHex),
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = tr(language, "0% UPOTEVU", "0% LOSS"),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(ExcelCellStyle.MONEY_IN.textHex)
                                )
                            }
                        }
                    }

                    Text(
                        text = filename,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // 2. High-Bill / Unpaid Alert Strip (only if active)
        if (summary.isTodayBillHigh || summary.totalBillsUnpaid > 0.0) {
            item {
                val alertMsg = when {
                    summary.isTodayBillHigh && summary.highBillAlertText.isNotBlank() -> summary.highBillAlertText
                    else -> tr(
                        language,
                        "Kuna bili zinazodaiwa (${FormatUtils.formatMoney(summary.totalBillsUnpaid, cur)}). Zimekaguliwa kwenye ukurasa wa Bili.",
                        "Unpaid bills pending (${FormatUtils.formatMoney(summary.totalBillsUnpaid, cur)}). Highlighted on the Bills tab."
                    )
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(ExcelCellStyle.HIGH_BILL.fillHex),
                    border = BorderStroke(1.dp, Color(ExcelCellStyle.HIGH_BILL.accentHex).copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = Color(ExcelCellStyle.HIGH_BILL.textHex),
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = alertMsg,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(ExcelCellStyle.HIGH_BILL.textHex),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // 3. Hero Obsidian Net Worth Monolith Card
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = ExcelEditorialTokens.ObsidianDark,
                border = BorderStroke(1.dp, ExcelEditorialTokens.BronzeAccent.copy(alpha = 0.55f)),
                shadowElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    ExcelEditorialTokens.ObsidianDark,
                                    ExcelEditorialTokens.SlateNavy
                                )
                            )
                        )
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccountBalanceWallet,
                            contentDescription = null,
                            tint = ExcelEditorialTokens.BronzeSoftInk,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = tr(language, "SALIO HALISI LA FEDHA", "VERIFIED CASH BALANCE"),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            color = ExcelEditorialTokens.BronzeSoftInk
                        )
                    }

                    Text(
                        text = FormatUtils.formatMoney(summary.verifiedCashBalance, cur),
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = ExpressiveDisplayFamily,
                            fontFeatureSettings = "tnum"
                        ),
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )

                    HorizontalDivider(color = ExcelEditorialTokens.BronzeAccent.copy(alpha = 0.35f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr(language, "Jumla ya Mali (Salio + Akiba)", "Total Net Worth (Cash + Savings)"),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFCAD4E0)
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = FormatUtils.formatMoney(summary.totalNetWorthWithSavings, cur),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = ExpressiveDisplayFamily,
                                    fontFeatureSettings = "tnum"
                                ),
                                fontWeight = FontWeight.Bold,
                                color = ExcelEditorialTokens.BronzeSoftInk
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White.copy(alpha = 0.10f)
                        ) {
                            Text(
                                text = "${summary.totalRecordsCount} ${tr(language, "rekodi", "records")}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        // 4. Financial Buckets Grid (Responsive 2-Column on >=340dp, crisp unclipped numbers)
        item {
            data class SummaryMetricItem(
                val label: String,
                val badge: String,
                val amountText: String,
                val style: ExcelCellStyle
            )

            val metrics = listOf(
                SummaryMetricItem(
                    label = tr(language, "Pesa Kuingia", "Money In"),
                    badge = tr(language, "MAPATO + ANKARA", "INCOME + INVOICES"),
                    amountText = FormatUtils.formatMoney(summary.totalMoneyIn, cur),
                    style = ExcelCellStyle.MONEY_IN
                ),
                SummaryMetricItem(
                    label = tr(language, "Matumizi Binafsi", "Direct Expenses"),
                    badge = tr(language, "PESA KUTOKA", "MONEY OUT"),
                    amountText = FormatUtils.formatMoney(summary.totalDirectExpenses, cur),
                    style = ExcelCellStyle.EXPENSE
                ),
                SummaryMetricItem(
                    label = tr(language, "Bili Zilizolipwa", "Paid Bills"),
                    badge = tr(language, "BILI KAMILI", "PAID BILLS"),
                    amountText = FormatUtils.formatMoney(summary.totalBillsPaid, cur),
                    style = if (summary.isTodayBillHigh) ExcelCellStyle.HIGH_BILL else ExcelCellStyle.BILL
                ),
                SummaryMetricItem(
                    label = tr(language, "Bili Zinazodaiwa", "Unpaid Bills"),
                    badge = tr(language, "INADAIWA", "PENDING BILLS"),
                    amountText = FormatUtils.formatMoney(summary.totalBillsUnpaid, cur),
                    style = if (summary.totalBillsUnpaid > 0) ExcelCellStyle.HIGH_BILL else ExcelCellStyle.BILL
                ),
                SummaryMetricItem(
                    label = tr(language, "Bili ya Nyumbani", "Household Bill"),
                    badge = tr(language, "NYUMBANI", "HOME"),
                    amountText = FormatUtils.formatMoney(summary.totalHouseholdBills, cur),
                    style = ExcelCellStyle.HOUSEHOLD
                ),
                SummaryMetricItem(
                    label = tr(language, "Akiba Iliyopo", "Savings Balance"),
                    badge = tr(language, "MFUKO WA AKIBA", "RESERVE"),
                    amountText = FormatUtils.formatMoney(summary.netSavingsBalance, cur),
                    style = ExcelCellStyle.SAVINGS
                ),
                SummaryMetricItem(
                    label = tr(language, "Zinazosubiri", "Pending Open"),
                    badge = "${summary.pendingCount} ${tr(language, "bado", "open")}",
                    amountText = FormatUtils.formatMoney(summary.pendingRemaining, cur),
                    style = ExcelCellStyle.HIGH_BILL
                )
            )

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val twoColumns = maxWidth >= 320.dp
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (twoColumns) {
                        metrics.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                pair.forEach { m ->
                                    SummaryMetricCard(
                                        title = m.label,
                                        badge = m.badge,
                                        amountText = m.amountText,
                                        style = m.style,
                                        cardSurface = cardSurface,
                                        cardBorder = cardBorder,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (pair.size == 1) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    } else {
                        metrics.forEach { m ->
                            SummaryMetricCard(
                                title = m.label,
                                badge = m.badge,
                                amountText = m.amountText,
                                style = m.style,
                                cardSurface = cardSurface,
                                cardBorder = cardBorder,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }

        // 5. Color Key Guide Card
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = cardSurface,
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = tr(language, "MWONGOZO WA RANGI KWENYE EXCEL", "WORKBOOK COLOR GUIDE"),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val guideItems = listOf(
                        Triple(tr(language, "Mapato (Bluu Slate)", "Money In (Slate)"), ExcelCellStyle.MONEY_IN, ""),
                        Triple(tr(language, "Matumizi (Rosewood)", "Expenses (Rosewood)"), ExcelCellStyle.EXPENSE, ""),
                        Triple(tr(language, "Bili (Kahawia)", "Bills (Warm Stone)"), ExcelCellStyle.BILL, ""),
                        Triple(tr(language, "Tahadhari (Zambarau)", "Alert / Pending (Plum)"), ExcelCellStyle.HIGH_BILL, ""),
                        Triple(tr(language, "Akiba (Indigo)", "Savings (Indigo)"), ExcelCellStyle.SAVINGS, ""),
                        Triple(tr(language, "Nyumbani (Fjord)", "Household (Fjord)"), ExcelCellStyle.HOUSEHOLD, "")
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        guideItems.forEach { (label, style, _) ->
                            Surface(
                                shape = CircleShape,
                                color = Color(style.fillHex),
                                border = BorderStroke(1.dp, Color(style.accentHex).copy(alpha = 0.25f))
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(Color(style.accentHex))
                                    )
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(style.textHex)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 6. Copyright & Audit Verification Footer
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (colors.isDark) MaterialTheme.colorScheme.surfaceContainerLow else ExcelEditorialTokens.WarmAlabaster,
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = summary.copyrightNotice,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = summary.copyrightCode,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryMetricCard(
    title: String,
    badge: String,
    amountText: String,
    style: ExcelCellStyle,
    cardSurface: Color,
    cardBorder: Color,
    modifier: Modifier = Modifier
) {
    val accent = Color(style.accentHex)
    val pillBg = Color(style.fillHex)
    val pillText = Color(style.textHex)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = cardSurface,
        border = BorderStroke(1.dp, cardBorder),
        modifier = modifier
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .background(accent)
            )
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = pillBg
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = pillText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = amountText,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = ExpressiveDisplayFamily,
                        fontFeatureSettings = "tnum"
                    ),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2
                )
            }
        }
    }
}

@Composable
private fun FramedLedgerSheetView(
    sheet: ExcelSheetModel,
    sheetIndex: Int,
    language: AppLanguage
) {
    val colors = LocalMengiColors.current
    val accent = Color(sheet.accentHex)
    val cardBorder = if (colors.isDark) colors.cardBorder else ExcelEditorialTokens.LedgerBorder

    // Skip merged executive title/subtitle banner rows in the interactive table because
    // the crisp Sheet Context Header Card below renders them cleanly without truncation.
    val tableRows = remember(sheet) {
        val headerIdx = sheet.rows.indexOfFirst { it.isHeaderRow }
        if (headerIdx > 0 && sheet.mergedRanges.isNotEmpty()) {
            sheet.rows.drop(headerIdx)
        } else {
            sheet.rows
        }
    }
    val dataEntryCount = remember(tableRows) {
        tableRows.count { row ->
            row.cells.isNotEmpty() && !row.isHeaderRow && row.cells.firstOrNull()?.style != ExcelCellStyle.TOTAL
        }
    }

    val colCount = remember(tableRows) {
        tableRows.maxOfOrNull { it.cells.size }?.coerceAtLeast(1) ?: 1
    }
    val colWidthsDp = remember(tableRows, colCount) {
        IntArray(colCount) { cIdx ->
            val maxChars = tableRows.maxOfOrNull { row ->
                row.cells.getOrNull(cIdx)?.textValue?.length ?: 0
            } ?: 10
            (maxChars * 8.6f + 32).toInt().coerceIn(112, 290)
        }
    }
    val hScroll = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Sheet Context Header Card + Scroll Affordance
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = if (colors.isDark) MaterialTheme.colorScheme.surface else ExcelEditorialTokens.IvoryPaper,
            border = BorderStroke(1.dp, cardBorder),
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
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = accent.copy(alpha = 0.14f),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = sheetTabIcon(sheetIndex),
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = sheet.name,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = ExpressiveDisplayFamily
                            ),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (sheet.subtitle.isNotBlank()) {
                            Text(
                                text = sheet.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2
                            )
                        }
                    }
                }

                if (colCount > 3) {
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        shape = CircleShape,
                        color = ExcelEditorialTokens.BronzeTintBg,
                        border = BorderStroke(1.dp, ExcelEditorialTokens.BronzeAccent.copy(alpha = 0.45f))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = tr(language, "Telezesha", "Swipe"),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = ExcelEditorialTokens.InkPrimary
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                tint = ExcelEditorialTokens.InkPrimary,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
            }
        }

        // Framed Architectural Ledger Table
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = ExcelEditorialTokens.IvoryPaper,
            border = BorderStroke(1.dp, ExcelEditorialTokens.LedgerBorder),
            shadowElevation = 2.dp,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .horizontalScroll(hScroll)
            ) {
                itemsIndexed(tableRows) { rIdx, row ->
                    if (row.cells.isEmpty()) {
                        Spacer(Modifier.height(10.dp))
                    } else {
                        val isHeader = row.isHeaderRow || row.cells.firstOrNull()?.style == ExcelCellStyle.HEADER
                        val isTotal = row.cells.firstOrNull()?.style == ExcelCellStyle.TOTAL

                        when {
                            isHeader -> LedgerHeaderRow(row, colCount, colWidthsDp)
                            isTotal -> {
                                if (dataEntryCount == 0 && rIdx == 1) {
                                    EmptySheetNoticeRow(
                                        colCount = colCount,
                                        colWidthsDp = colWidthsDp,
                                        language = language
                                    )
                                }
                                LedgerTotalRow(row, colCount, colWidthsDp)
                            }
                            else -> LedgerDataRow(row, colCount, colWidthsDp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LedgerHeaderRow(
    row: ExcelRowModel,
    colCount: Int,
    colWidthsDp: IntArray
) {
    Column {
        Row(
            modifier = Modifier.background(ExcelEditorialTokens.SlateNavy)
        ) {
            Spacer(
                modifier = Modifier
                    .width(4.dp)
                    .height(44.dp)
                    .background(ExcelEditorialTokens.BronzeAccent)
            )
            for (cIdx in 0 until colCount) {
                val cell = row.cells.getOrNull(cIdx)
                val isNumericHeader = cell?.textValue?.contains("+") == true ||
                    cell?.textValue?.contains("-") == true ||
                    cell?.textValue?.contains("Amount", ignoreCase = true) == true ||
                    cell?.textValue?.contains("Kiasi", ignoreCase = true) == true ||
                    cell?.textValue?.contains("Salio", ignoreCase = true) == true ||
                    cell?.textValue?.contains("Baki", ignoreCase = true) == true ||
                    cell?.textValue?.contains("Balance", ignoreCase = true) == true
                Box(
                    contentAlignment = if (isNumericHeader) Alignment.CenterEnd else Alignment.CenterStart,
                    modifier = Modifier
                        .width(colWidthsDp[cIdx].dp)
                        .border(0.5.dp, Color(0xFF33475E))
                        .padding(horizontal = 12.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = cell?.textValue.orEmpty(),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        textAlign = if (isNumericHeader) TextAlign.End else TextAlign.Start,
                        maxLines = 2
                    )
                }
            }
        }
        val totalWidth = colWidthsDp.sum().dp + 4.dp
        Box(
            modifier = Modifier
                .width(totalWidth)
                .height(2.5.dp)
                .background(ExcelEditorialTokens.BronzeAccent)
        )
    }
}

@Composable
private fun LedgerDataRow(
    row: ExcelRowModel,
    colCount: Int,
    colWidthsDp: IntArray
) {
    val semanticStyle = row.cells
        .map { it.style }
        .firstOrNull {
            it != ExcelCellStyle.DEFAULT &&
                it != ExcelCellStyle.ZEBRA_ALT &&
                it != ExcelCellStyle.SUBTLE
        } ?: ExcelCellStyle.DEFAULT
    val rowBaseBg = row.cells.firstOrNull()?.style?.let { Color(it.fillHex) }
        ?: ExcelEditorialTokens.IvoryPaper

    Row(
        modifier = Modifier
            .background(rowBaseBg)
            .border(0.5.dp, Color(0xFFE7E2D8)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 4.dp left semantic category indicator bar
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(48.dp)
                .background(Color(semanticStyle.accentHex))
        )
        for (cIdx in 0 until colCount) {
            val cell = row.cells.getOrNull(cIdx)
            val style = cell?.style ?: ExcelCellStyle.DEFAULT
            val isSemanticCell = style != ExcelCellStyle.DEFAULT &&
                style != ExcelCellStyle.ZEBRA_ALT &&
                style != ExcelCellStyle.SUBTLE
            val cellBg = if (isSemanticCell) Color(style.fillHex) else Color.Transparent
            val cellTextColor = if (isSemanticCell) Color(style.textHex) else ExcelEditorialTokens.InkPrimary

            Box(
                contentAlignment = if (cell?.isNumber == true) Alignment.CenterEnd else Alignment.CenterStart,
                modifier = Modifier
                    .width(colWidthsDp[cIdx].dp)
                    .background(cellBg)
                    .padding(horizontal = 12.dp, vertical = 11.dp)
            ) {
                Text(
                    text = cell?.textValue.orEmpty(),
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFeatureSettings = if (cell?.isNumber == true) "tnum" else null
                    ),
                    fontWeight = if (style.isBold || cell?.isNumber == true) FontWeight.SemiBold else FontWeight.Normal,
                    color = cellTextColor,
                    textAlign = if (cell?.isNumber == true) TextAlign.End else TextAlign.Start,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun LedgerTotalRow(
    row: ExcelRowModel,
    colCount: Int,
    colWidthsDp: IntArray
) {
    val totalWidth = colWidthsDp.sum().dp + 4.dp
    Column {
        Box(
            modifier = Modifier
                .width(totalWidth)
                .height(2.dp)
                .background(ExcelEditorialTokens.BronzeAccent)
        )
        Row(
            modifier = Modifier.background(ExcelEditorialTokens.TotalsRowBg),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(48.dp)
                    .background(ExcelEditorialTokens.ObsidianDark)
            )
            for (cIdx in 0 until colCount) {
                val cell = row.cells.getOrNull(cIdx)
                val style = cell?.style ?: ExcelCellStyle.TOTAL
                Box(
                    contentAlignment = if (cell?.isNumber == true) Alignment.CenterEnd else Alignment.CenterStart,
                    modifier = Modifier
                        .width(colWidthsDp[cIdx].dp)
                        .padding(horizontal = 12.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = cell?.textValue.orEmpty(),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = if (cell?.isNumber == true) ExpressiveDisplayFamily else MaterialTheme.typography.bodySmall.fontFamily,
                            fontFeatureSettings = if (cell?.isNumber == true) "tnum" else null
                        ),
                        fontWeight = FontWeight.Bold,
                        color = if (style == ExcelCellStyle.HIGH_BILL) {
                            Color(ExcelCellStyle.HIGH_BILL.textHex)
                        } else {
                            ExcelEditorialTokens.InkPrimary
                        },
                        textAlign = if (cell?.isNumber == true) TextAlign.End else TextAlign.Start,
                        maxLines = 2
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptySheetNoticeRow(
    colCount: Int,
    colWidthsDp: IntArray,
    language: AppLanguage
) {
    val totalWidth = colWidthsDp.sum().dp + 4.dp
    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = Modifier
            .width(totalWidth)
            .background(ExcelEditorialTokens.WarmAlabaster)
            .padding(horizontal = 18.dp, vertical = 22.dp)
    ) {
        Text(
            text = tr(language, "Hakuna rekodi bado.", "No records yet."),
            style = MaterialTheme.typography.bodySmall,
            color = ExcelEditorialTokens.InkMuted
        )
    }
}

private fun sheetTabIcon(idx: Int): ImageVector = when (idx) {
    0 -> Icons.Rounded.Assessment
    1 -> Icons.Rounded.SwapHoriz
    2 -> Icons.AutoMirrored.Rounded.ReceiptLong
    3 -> Icons.Rounded.Savings
    4 -> Icons.Rounded.Home
    else -> Icons.Rounded.Schedule
}

private fun countDataRows(sheet: ExcelSheetModel): Int {
    val headerIdx = sheet.rows.indexOfFirst { it.isHeaderRow }
    val body = if (headerIdx >= 0) sheet.rows.drop(headerIdx + 1) else sheet.rows
    return body.count { row ->
        row.cells.isNotEmpty() &&
            !row.isHeaderRow &&
            row.cells.firstOrNull()?.style != ExcelCellStyle.TOTAL &&
            row.cells.firstOrNull()?.style != ExcelCellStyle.TITLE &&
            row.cells.firstOrNull()?.style != ExcelCellStyle.SUBTITLE
    }
}
