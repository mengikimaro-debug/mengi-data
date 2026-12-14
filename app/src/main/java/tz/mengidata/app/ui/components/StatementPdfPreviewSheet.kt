package tz.mengidata.app.ui.components

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FitScreen
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TabletMac
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import tz.mengidata.app.data.pdf.PdfPageFormat
import tz.mengidata.app.i18n.AppLanguage
import tz.mengidata.app.i18n.PeriodFilter
import tz.mengidata.app.i18n.tr
import tz.mengidata.app.ui.theme.LocalMengiColors
import java.io.File
import kotlin.math.roundToInt

enum class PdfDocumentKind {
    STATEMENT,
    INVOICE,
    SAVED_PUBLIC_PDF
}

data class StatementPdfPreviewState(
    val filename: String,
    val period: PeriodFilter = PeriodFilter.MONTH,
    val periodLabel: String = "",
    val pdfBytes: ByteArray,
    val cachedFile: File,
    val entryCount: Int = 0,
    val fileSizeKb: Int,
    val settledCount: Int = 0,
    val awaitingIncomingCount: Int = 0,
    val awaitingIncomingAmount: Double = 0.0,
    val awaitingOutgoingCount: Int = 0,
    val awaitingOutgoingAmount: Double = 0.0,
    val currency: String = "TZS",
    val documentKind: PdfDocumentKind = PdfDocumentKind.STATEMENT,
    val documentTitleSw: String = "",
    val documentTitleEn: String = "",
    val subtitleInfo: String = "",
    val invoiceId: String? = null,
    val pageFormat: PdfPageFormat = PdfPageFormat.AUTO_DEVICE,
    val canRegenerateFormat: Boolean = true
)

/**
 * Universal Flexible Multi-Device & Multi-Size Native PDF Viewer & Exporter.
 * Automatically detects whether the user is opening the PDF on a Phone, Tablet, or Desktop screen,
 * supports switching the physical PDF format (Auto, Simu/Phone, Tablet, Desktop Wide, A4, Letter),
 * and provides pinch-to-zoom, double-tap zoom, fit-width/fit-page, and 2-page desktop spread mode.
 */
@Composable
fun StatementPdfPreviewDialog(
    preview: StatementPdfPreviewState,
    language: AppLanguage,
    onSelectFormat: (PdfPageFormat, Int) -> Unit = { _, _ -> },
    onSaveToDevice: () -> Unit,
    onOpenExternal: () -> Unit,
    onSharePdf: () -> Unit,
    onPrintPdf: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalMengiColors.current
    var pageCount by remember(preview.cachedFile, preview.pdfBytes.size, preview.pageFormat) { mutableIntStateOf(0) }
    var actualPageAspect by remember(preview.cachedFile, preview.pdfBytes.size, preview.pageFormat) {
        mutableFloatStateOf(preview.pageFormat.aspectRatio)
    }
    var actualDimensionsLabel by remember(preview.cachedFile, preview.pdfBytes.size, preview.pageFormat) {
        mutableStateOf(preview.pageFormat.dimensionsLabel)
    }
    var renderError by remember(preview.cachedFile, preview.pdfBytes.size) { mutableStateOf<String?>(null) }

    // Interactive zoom & layout state
    var zoomScale by remember(preview.pageFormat) { mutableFloatStateOf(1f) }
    var panOffset by remember(preview.pageFormat) { mutableStateOf(Offset.Zero) }
    var desktopTwoPageSpread by remember { mutableStateOf(false) }
    var fitFullWidth by remember { mutableStateOf(true) }

    LaunchedEffect(preview.cachedFile, preview.pdfBytes.size, preview.pageFormat) {
        withContext(Dispatchers.IO) {
            runCatching {
                preview.cachedFile.parentFile?.mkdirs()
                preview.cachedFile.writeBytes(preview.pdfBytes)
                ParcelFileDescriptor.open(preview.cachedFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        val count = renderer.pageCount
                        var ratio = preview.pageFormat.aspectRatio
                        var dimLabel = preview.pageFormat.dimensionsLabel
                        if (count > 0) {
                            renderer.openPage(0).use { firstPage ->
                                val w = firstPage.width.coerceAtLeast(1)
                                val h = firstPage.height.coerceAtLeast(1)
                                ratio = w.toFloat() / h.toFloat()
                                dimLabel = "${w}×${h} pt"
                            }
                        }
                        Triple(count, ratio, dimLabel)
                    }
                }
            }.onSuccess { (count, ratio, dimLabel) ->
                pageCount = count
                actualPageAspect = ratio
                actualDimensionsLabel = dimLabel
                renderError = null
            }.onFailure { err ->
                pageCount = 0
                renderError = err.localizedMessage ?: "PDF_RENDER_ERROR"
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
        ) {
            val screenWidthDp = maxWidth.value.roundToInt().coerceAtLeast(320)
            val isDesktopOrWide = screenWidthDp >= 840
            val isTabletOrMedium = screenWidthDp in 600..839
            val detectedDeviceLabel = PdfPageFormat.deviceCategoryLabel(screenWidthDp, language)
            val effectiveFormat = PdfPageFormat.resolveEffectiveFormat(preview.pageFormat, screenWidthDp)

            // When opened in AUTO_DEVICE mode, ensure the PDF bytes match the current screen width
            var autoSyncedWidthBucket by remember { mutableIntStateOf(-1) }
            val currentBucket = when {
                screenWidthDp < 600 -> 0
                screenWidthDp < 840 -> 1
                else -> 2
            }
            LaunchedEffect(currentBucket, preview.pageFormat, preview.canRegenerateFormat) {
                if (preview.canRegenerateFormat && preview.pageFormat == PdfPageFormat.AUTO_DEVICE && autoSyncedWidthBucket != currentBucket) {
                    autoSyncedWidthBucket = currentBucket
                    onSelectFormat(PdfPageFormat.AUTO_DEVICE, screenWidthDp)
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.background,
                shape = if (isDesktopOrWide) OneUiDialogShape else RoundedCornerShape(0.dp),
                border = if (isDesktopOrWide) BorderStroke(1.dp, colors.cardBorder) else null,
                tonalElevation = 0.dp,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(if (isDesktopOrWide) 16.dp else 0.dp)
                    .testTag("statement_pdf_preview_dialog")
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // ==================== 1. TOP ADAPTIVE HEADER BAR ====================
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = colors.incomeSoft,
                                    modifier = Modifier.size(42.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.PictureAsPdf,
                                            contentDescription = null,
                                            tint = colors.income,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    val defaultTitleSw = when (preview.documentKind) {
                                        PdfDocumentKind.INVOICE -> "Ankara Rasmi (PDF)"
                                        PdfDocumentKind.SAVED_PUBLIC_PDF -> "Faili la PDF"
                                        PdfDocumentKind.STATEMENT -> "Taarifa ya Fedha (PDF)"
                                    }
                                    val defaultTitleEn = when (preview.documentKind) {
                                        PdfDocumentKind.INVOICE -> "Official Invoice PDF"
                                        PdfDocumentKind.SAVED_PUBLIC_PDF -> "Saved PDF Document"
                                        PdfDocumentKind.STATEMENT -> "Financial Statement PDF"
                                    }
                                    val headerTitle = if (language == AppLanguage.EN) {
                                        preview.documentTitleEn.ifBlank { defaultTitleEn }
                                    } else {
                                        preview.documentTitleSw.ifBlank { defaultTitleSw }
                                    }
                                    Text(
                                        text = headerTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val metaPrefix = preview.subtitleInfo.ifBlank {
                                        preview.periodLabel.ifBlank {
                                            if (language == AppLanguage.EN) preview.period.labelEn else preview.period.labelSw
                                        }
                                    }
                                    val pagesText = if (pageCount > 0) {
                                        " · $pageCount ${tr(language, "kurasa", "pages")}"
                                    } else {
                                        ""
                                    }
                                    Text(
                                        text = "$metaPrefix · ${preview.fileSizeKb} KB · $actualDimensionsLabel$pagesText",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            // Active Device Form-Factor Badge + Close Button
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = colors.subtleSurface,
                                    border = BorderStroke(1.dp, colors.cardBorder)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = when {
                                                isDesktopOrWide -> Icons.Rounded.Computer
                                                isTabletOrMedium -> Icons.Rounded.TabletMac
                                                else -> Icons.Rounded.PhoneAndroid
                                            },
                                            contentDescription = null,
                                            tint = colors.income,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = detectedDeviceLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }

                                IconButton(
                                    onClick = onDismiss,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("statement_pdf_close_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = tr(language, "Funga", "Close"),
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = colors.cardBorder)

                    // ==================== 2. FLEXIBLE FORMAT & ZOOM TOOLBAR (PHONE / TABLET / DESKTOP / A4) ====================
                    Surface(
                        color = colors.subtleSurface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (preview.canRegenerateFormat) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = tr(language, "Ukubwa wa PDF:", "PDF Size:"),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(end = 2.dp)
                                    )
                                    PdfPageFormat.entries.forEach { fmt ->
                                        val isSelected = preview.pageFormat == fmt
                                        val fmtIcon: ImageVector = when (fmt) {
                                            PdfPageFormat.AUTO_DEVICE -> Icons.Rounded.Devices
                                            PdfPageFormat.PHONE_MOBILE -> Icons.Rounded.PhoneAndroid
                                            PdfPageFormat.TABLET_READER -> Icons.Rounded.TabletMac
                                            PdfPageFormat.DESKTOP_WIDESCREEN -> Icons.Rounded.Computer
                                            PdfPageFormat.A4_STANDARD -> Icons.Rounded.Description
                                            PdfPageFormat.LETTER_US -> Icons.Rounded.Description
                                        }
                                        val label = if (fmt == PdfPageFormat.AUTO_DEVICE) {
                                            "${fmt.localizedShortBadge(language)} (${effectiveFormat.localizedShortBadge(language)})"
                                        } else {
                                            "${fmt.localizedShortBadge(language)} · ${fmt.pageWidthPt}×${fmt.pageHeightPt}"
                                        }
                                        Surface(
                                            shape = CircleShape,
                                            color = if (isSelected) colors.income else MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(
                                                1.dp,
                                                if (isSelected) colors.income else colors.cardBorder
                                            ),
                                            modifier = Modifier
                                                .height(34.dp)
                                                .clickable {
                                                    zoomScale = 1f
                                                    panOffset = Offset.Zero
                                                    onSelectFormat(fmt, screenWidthDp)
                                                }
                                                .testTag("pdf_format_chip_${fmt.key}")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = fmtIcon,
                                                    contentDescription = null,
                                                    tint = if (isSelected) Color.White else colors.income,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Text(
                                                    text = label,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Interactive Zoom & Fit Controls + Status Pills
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Zoom Out
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, colors.cardBorder),
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clickable {
                                            zoomScale = (zoomScale - 0.25f).coerceIn(0.75f, 3.0f)
                                            if (zoomScale <= 1.01f) panOffset = Offset.Zero
                                        }
                                        .testTag("pdf_zoom_out_btn")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Remove,
                                            contentDescription = tr(language, "Punguza Ukubwa", "Zoom Out"),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }

                                // Zoom Percentage Pill (Tap to Reset 100%)
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, colors.cardBorder),
                                    modifier = Modifier
                                        .height(32.dp)
                                        .clickable {
                                            zoomScale = 1f
                                            panOffset = Offset.Zero
                                        }
                                        .testTag("pdf_zoom_reset_btn")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 10.dp)
                                    ) {
                                        Text(
                                            text = "${(zoomScale * 100).roundToInt()}%",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                // Zoom In
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, colors.cardBorder),
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clickable {
                                            zoomScale = (zoomScale + 0.25f).coerceIn(0.75f, 3.0f)
                                        }
                                        .testTag("pdf_zoom_in_btn")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Add,
                                            contentDescription = tr(language, "Ongeza Ukubwa", "Zoom In"),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }

                                // Fit Width vs Compact Page Toggle
                                Surface(
                                    shape = CircleShape,
                                    color = if (fitFullWidth) colors.incomeSoft else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, if (fitFullWidth) colors.income else colors.cardBorder),
                                    modifier = Modifier
                                        .height(32.dp)
                                        .clickable {
                                            fitFullWidth = !fitFullWidth
                                            zoomScale = 1f
                                            panOffset = Offset.Zero
                                        }
                                        .testTag("pdf_fit_mode_btn")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.FitScreen,
                                            contentDescription = null,
                                            tint = colors.income,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = if (fitFullWidth) {
                                                tr(language, "Jaza Skrini", "Fit Screen")
                                            } else {
                                                tr(language, "Ukurasa Mzima", "Fit Page")
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.income
                                        )
                                    }
                                }

                                // Desktop / Tablet 2-Page Spread Toggle when multiple pages exist
                                if ((isDesktopOrWide || isTabletOrMedium) && pageCount > 1) {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (desktopTwoPageSpread) colors.incomeSoft else MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, if (desktopTwoPageSpread) colors.income else colors.cardBorder),
                                        modifier = Modifier
                                            .height(32.dp)
                                            .clickable { desktopTwoPageSpread = !desktopTwoPageSpread }
                                            .testTag("pdf_spread_toggle_btn")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp),
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = if (desktopTwoPageSpread) Icons.Rounded.GridView else Icons.Rounded.ViewAgenda,
                                                contentDescription = null,
                                                tint = colors.income,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = if (desktopTwoPageSpread) {
                                                    tr(language, "Kurasa 2 (Desktop)", "2-Page Spread")
                                                } else {
                                                    tr(language, "Ukurasa 1", "1-Page Flow")
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = colors.income
                                            )
                                        }
                                    }
                                }

                                if (preview.documentKind == PdfDocumentKind.STATEMENT) {
                                    StatusPill(
                                        text = tr(
                                            language,
                                            "✓ Imelipwa: ${preview.settledCount}",
                                            "✓ Settled: ${preview.settledCount}"
                                        ),
                                        containerColor = colors.incomeSoft,
                                        contentColor = colors.income
                                    )
                                    if (preview.awaitingIncomingCount > 0) {
                                        StatusPill(
                                            text = tr(
                                                language,
                                                "Inasubiri: ${preview.awaitingIncomingCount}",
                                                "Awaiting In: ${preview.awaitingIncomingCount}"
                                            ),
                                            containerColor = colors.warningSoft,
                                            contentColor = colors.warning
                                        )
                                    }
                                    if (preview.awaitingOutgoingCount > 0) {
                                        StatusPill(
                                            text = tr(
                                                language,
                                                "Bado Kulipa: ${preview.awaitingOutgoingCount}",
                                                "Remaining Out: ${preview.awaitingOutgoingCount}"
                                            ),
                                            containerColor = colors.expenseSoft,
                                            contentColor = colors.expense
                                        )
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = colors.cardBorder)

                    // ==================== 3. ADAPTIVE RENDERED PDF PAGES CANVAS AREA ====================
                    val maxPageWidthDp = when {
                        !fitFullWidth -> 480.dp
                        isDesktopOrWide -> 980.dp
                        isTabletOrMedium -> 760.dp
                        else -> 600.dp
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                            .clipToBounds()
                            .pointerInput(preview.pageFormat) {
                                detectTransformGestures { _, pan, zoom, _ ->
                                    val newScale = (zoomScale * zoom).coerceIn(0.75f, 3.0f)
                                    zoomScale = newScale
                                    panOffset = if (newScale > 1.02f) {
                                        Offset(
                                            x = (panOffset.x + pan.x).coerceIn(-600f, 600f),
                                            y = (panOffset.y + pan.y).coerceIn(-600f, 600f)
                                        )
                                    } else {
                                        Offset.Zero
                                    }
                                }
                            }
                            .pointerInput(preview.pageFormat) {
                                detectTapGestures(
                                    onDoubleTap = {
                                        if (zoomScale > 1.15f) {
                                            zoomScale = 1f
                                            panOffset = Offset.Zero
                                        } else {
                                            zoomScale = 1.75f
                                        }
                                    }
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        when {
                            renderError != null -> {
                                MengiCard(
                                    modifier = Modifier
                                        .padding(24.dp)
                                        .widthIn(max = 460.dp)
                                ) {
                                    Text(
                                        text = tr(
                                            language,
                                            "Faili la PDF limeundwa (${preview.fileSizeKb} KB), lakini onyesho la ndani halikuweza kufunguka. Tumia 'Hifadhi PDF' au 'Tuma' hapa chini.",
                                            "PDF generated (${preview.fileSizeKb} KB), but inline preview could not open. Use Save or Share below."
                                        ),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                            pageCount <= 0 -> {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    CircularProgressIndicator(color = colors.income)
                                    Text(
                                        text = tr(language, "Inatengeneza PDF kulingana na ukubwa...", "Rendering adaptive PDF pages..."),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            desktopTwoPageSpread && (isDesktopOrWide || isTabletOrMedium) && pageCount > 1 -> {
                                LazyVerticalGrid(
                                    columns = GridCells.Fixed(2),
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer(
                                            scaleX = zoomScale,
                                            scaleY = zoomScale,
                                            translationX = panOffset.x,
                                            translationY = panOffset.y
                                        ),
                                    contentPadding = PaddingValues(16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    items(
                                        count = pageCount,
                                        key = { index -> "${preview.cachedFile.absolutePath}_${preview.pageFormat.key}_$index" }
                                    ) { pageIndex ->
                                        RenderedPdfPageCard(
                                            file = preview.cachedFile,
                                            fileSize = preview.pdfBytes.size,
                                            pageIndex = pageIndex,
                                            totalPages = pageCount,
                                            pageAspectRatio = actualPageAspect,
                                            dimensionsLabel = actualDimensionsLabel,
                                            language = language
                                        )
                                    }
                                }
                            }
                            else -> {
                                LazyColumn(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .fillMaxWidth()
                                        .widthIn(max = maxPageWidthDp)
                                        .graphicsLayer(
                                            scaleX = zoomScale,
                                            scaleY = zoomScale,
                                            translationX = panOffset.x,
                                            translationY = panOffset.y
                                        ),
                                    contentPadding = PaddingValues(
                                        horizontal = if (isDesktopOrWide) 24.dp else 10.dp,
                                        vertical = 12.dp
                                    ),
                                    verticalArrangement = Arrangement.spacedBy(14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    items(
                                        count = pageCount,
                                        key = { index -> "${preview.cachedFile.absolutePath}_${preview.pageFormat.key}_${preview.pdfBytes.size}_$index" }
                                    ) { pageIndex ->
                                        RenderedPdfPageCard(
                                            file = preview.cachedFile,
                                            fileSize = preview.pdfBytes.size,
                                            pageIndex = pageIndex,
                                            totalPages = pageCount,
                                            pageAspectRatio = actualPageAspect,
                                            dimensionsLabel = actualDimensionsLabel,
                                            language = language
                                        )
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = colors.cardBorder)

                    // ==================== 4. BOTTOM ACTION BAR ====================
                    var savedToPhone by remember(preview.filename, preview.pageFormat) { mutableStateOf(false) }
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 3.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (savedToPhone) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = colors.incomeSoft,
                                    border = BorderStroke(1.dp, colors.income.copy(alpha = 0.45f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("statement_pdf_saved_banner")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = tr(
                                                language,
                                                "✓ PDF (${effectiveFormat.localizedShortBadge(language)} · $actualDimensionsLabel) imehifadhiwa (Documents/Mengidata/Ankara & Download/Mengidata)",
                                                "✓ PDF (${effectiveFormat.localizedShortBadge(language)} · $actualDimensionsLabel) saved (Documents/Mengidata/Ankara & Download/Mengidata)"
                                            ),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.income,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }

                            if (isDesktopOrWide) {
                                // Single executive row of all 4 actions on wide/Desktop screens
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
                                            containerColor = colors.income,
                                            contentColor = Color.White
                                        ),
                                        modifier = Modifier
                                            .weight(1.2f)
                                            .height(48.dp)
                                            .testTag("statement_pdf_save_btn")
                                    ) {
                                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = if (savedToPhone) {
                                                tr(language, "✓ Imehifadhiwa PDF", "✓ PDF Saved")
                                            } else {
                                                tr(language, "Hifadhi PDF (${effectiveFormat.localizedShortBadge(language)})", "Save PDF (${effectiveFormat.localizedShortBadge(language)})")
                                            },
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                    }

                                    FilledTonalButton(
                                        onClick = onSharePdf,
                                        shape = CircleShape,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("statement_pdf_share_btn")
                                    ) {
                                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = tr(language, "Tuma PDF", "Share PDF"),
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                    }

                                    OutlinedButton(
                                        onClick = onOpenExternal,
                                        shape = CircleShape,
                                        modifier = Modifier
                                            .weight(1.2f)
                                            .height(48.dp)
                                            .testTag("statement_pdf_open_external_btn")
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(17.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = tr(language, "Fungua Kwenye App Nyingine", "Open External App"),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    OutlinedButton(
                                        onClick = onPrintPdf,
                                        shape = CircleShape,
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("statement_pdf_print_btn")
                                    ) {
                                        Icon(Icons.Rounded.Print, contentDescription = tr(language, "Chapisha", "Print"), modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(tr(language, "Chapisha", "Print"), maxLines = 1)
                                    }
                                }
                            } else {
                                // Phone / Compact 2x2 action grid
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            savedToPhone = true
                                            onSaveToDevice()
                                        },
                                        shape = CircleShape,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = colors.income,
                                            contentColor = Color.White
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("statement_pdf_save_btn")
                                    ) {
                                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = if (savedToPhone) {
                                                tr(language, "✓ Imehifadhiwa", "✓ PDF Saved")
                                            } else {
                                                tr(language, "Hifadhi (${effectiveFormat.localizedShortBadge(language)})", "Save (${effectiveFormat.localizedShortBadge(language)})")
                                            },
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                    }

                                    FilledTonalButton(
                                        onClick = onSharePdf,
                                        shape = CircleShape,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("statement_pdf_share_btn")
                                    ) {
                                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = tr(language, "Tuma PDF", "Share PDF"),
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = onOpenExternal,
                                        shape = CircleShape,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("statement_pdf_open_external_btn")
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(17.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = tr(language, "Fungua Kwenye App Nyingine", "Open External App"),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    OutlinedButton(
                                        onClick = onPrintPdf,
                                        shape = CircleShape,
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("statement_pdf_print_btn")
                                    ) {
                                        Icon(Icons.Rounded.Print, contentDescription = tr(language, "Chapisha", "Print"), modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(tr(language, "Chapisha", "Print"), maxLines = 1)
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

@Composable
private fun RenderedPdfPageCard(
    file: File,
    fileSize: Int,
    pageIndex: Int,
    totalPages: Int,
    pageAspectRatio: Float,
    dimensionsLabel: String,
    language: AppLanguage
) {
    val colors = LocalMengiColors.current
    val bitmap by produceState<Bitmap?>(
        initialValue = null,
        key1 = file.absolutePath,
        key2 = pageIndex,
        key3 = fileSize
    ) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        if (pageIndex !in 0 until renderer.pageCount) return@runCatching null
                        renderer.openPage(pageIndex).use { page ->
                            val targetW = (page.width * 2).coerceIn(640, 1840)
                            val targetH = ((targetW.toFloat() / page.width.coerceAtLeast(1)) * page.height)
                                .toInt()
                                .coerceIn(640, 2240)
                            Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888).apply {
                                eraseColor(AndroidColor.WHITE)
                                page.render(this, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            }
                        }
                    }
                }
            }.getOrNull()
        }
    }

    val safeAspect = pageAspectRatio.coerceIn(0.45f, 1.85f)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color(0xFFF7F5F0),
            border = BorderStroke(1.dp, colors.cardBorder),
            shadowElevation = 3.dp,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(safeAspect)
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                val bmp = bitmap
                if (bmp != null && !bmp.isRecycled) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "${tr(language, "Ukurasa", "Page")} ${pageIndex + 1} / $totalPages ($dimensionsLabel)",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    CircularProgressIndicator(
                        color = colors.income,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${tr(language, "Ukurasa", "Page")} ${pageIndex + 1} / $totalPages",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = dimensionsLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
