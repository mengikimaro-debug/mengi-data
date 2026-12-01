package tz.mengidata.app.ui.components

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Share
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import tz.mengidata.app.i18n.AppLanguage
import tz.mengidata.app.i18n.PeriodFilter
import tz.mengidata.app.i18n.tr
import tz.mengidata.app.ui.theme.LocalMengiColors
import java.io.File

data class StatementPdfPreviewState(
    val filename: String,
    val period: PeriodFilter,
    val periodLabel: String = "",
    val pdfBytes: ByteArray,
    val cachedFile: File,
    val entryCount: Int,
    val fileSizeKb: Int,
    val settledCount: Int = 0,
    val awaitingIncomingCount: Int = 0,
    val awaitingIncomingAmount: Double = 0.0,
    val awaitingOutgoingCount: Int = 0,
    val awaitingOutgoingAmount: Double = 0.0,
    val currency: String = "TZS"
)

/**
 * Full-screen native PdfRenderer Financial Statement PDF Viewer & Exporter.
 * Renders every page directly inside VaultLedger™ without crashing if external viewers
 * or SAF pickers fail on the user's device, while offering one-tap Save, Share, Print & External Open.
 */
@Composable
fun StatementPdfPreviewDialog(
    preview: StatementPdfPreviewState,
    language: AppLanguage,
    onSaveToDevice: () -> Unit,
    onOpenExternal: () -> Unit,
    onSharePdf: () -> Unit,
    onPrintPdf: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalMengiColors.current
    var pageCount by remember(preview.cachedFile) { mutableIntStateOf(0) }
    var renderError by remember(preview.cachedFile) { mutableStateOf<String?>(null) }

    LaunchedEffect(preview.cachedFile, preview.pdfBytes.size) {
        withContext(Dispatchers.IO) {
            runCatching {
                if (!preview.cachedFile.exists() || preview.cachedFile.length() == 0L) {
                    preview.cachedFile.parentFile?.mkdirs()
                    preview.cachedFile.writeBytes(preview.pdfBytes)
                }
                ParcelFileDescriptor.open(preview.cachedFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        renderer.pageCount
                    }
                }
            }.onSuccess { count ->
                pageCount = count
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
        Surface(
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .testTag("statement_pdf_preview_dialog")
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Top Header Bar
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp,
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
                                modifier = Modifier.size(40.dp)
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
                                Text(
                                    text = tr(language, "Taarifa ya Fedha (PDF)", "Financial Statement PDF"),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val periodName = preview.periodLabel.ifBlank {
                                    if (language == AppLanguage.EN) preview.period.labelEn else preview.period.labelSw
                                }
                                val pagesText = if (pageCount > 0) {
                                    " · $pageCount ${tr(language, "kurasa", "pages")}"
                                } else {
                                    ""
                                }
                                Text(
                                    text = "$periodName · ${preview.fileSizeKb} KB$pagesText",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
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

                HorizontalDivider(color = colors.cardBorder)

                // Automatic Recognition Summary Strip (Imeshalipwa Tayari vs Inasubiri Kuingia / Kulipwa)
                Surface(
                    color = colors.subtleSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill(
                            text = tr(
                                language,
                                "✓ Imelipwa Tayari: ${preview.settledCount}",
                                "✓ Settled: ${preview.settledCount}"
                            ),
                            containerColor = colors.incomeSoft,
                            contentColor = colors.income
                        )
                        StatusPill(
                            text = tr(
                                language,
                                "Inasubiri Kuingia: ${preview.awaitingIncomingCount}",
                                "Awaiting In: ${preview.awaitingIncomingCount}"
                            ),
                            containerColor = colors.warningSoft,
                            contentColor = colors.warning
                        )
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

                HorizontalDivider(color = colors.cardBorder)

                // Rendered Pages Canvas Area
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceContainerLowest),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        renderError != null -> {
                            MengiCard(
                                modifier = Modifier
                                    .padding(24.dp)
                                    .widthIn(max = 420.dp)
                            ) {
                                Text(
                                    text = tr(
                                        language,
                                        "Faili la Taarifa PDF limeundwa (${preview.fileSizeKb} KB), lakini onyesho la ndani halikuweza kufunguka. Tumia 'Hifadhi PDF' au 'Tuma' hapa chini.",
                                        "Statement PDF generated (${preview.fileSizeKb} KB), but inline preview could not open. Use Save or Share below."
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
                                    text = tr(language, "Inapakia kurasa za Taarifa PDF...", "Rendering Statement PDF pages..."),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        else -> {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .widthIn(max = 760.dp),
                                contentPadding = PaddingValues(14.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                items(
                                    count = pageCount,
                                    key = { index -> "${preview.cachedFile.absolutePath}_$index" }
                                ) { pageIndex ->
                                    RenderedPdfPageCard(
                                        file = preview.cachedFile,
                                        pageIndex = pageIndex,
                                        totalPages = pageCount,
                                        language = language
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = colors.cardBorder)

                // Bottom Action Bar
                var savedToPhone by remember(preview.filename) { mutableStateOf(false) }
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
                                            "✓ PDF imehifadhiwa kwenye Simu (Documents/Mengidata/Ankara & Download/Mengidata)",
                                            "✓ PDF saved to Phone (Documents/Mengidata/Ankara & Download/Mengidata)"
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.income,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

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
                                        tr(language, "✓ Imehifadhiwa PDF", "✓ PDF Saved")
                                    } else {
                                        tr(language, "Hifadhi PDF", "Save PDF")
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
                                    text = tr(language, "Tuma", "Share"),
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

@Composable
private fun RenderedPdfPageCard(
    file: File,
    pageIndex: Int,
    totalPages: Int,
    language: AppLanguage
) {
    val colors = LocalMengiColors.current
    val bitmap by produceState<Bitmap?>(initialValue = null, key1 = file.absolutePath, key2 = pageIndex) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        if (pageIndex !in 0 until renderer.pageCount) return@runCatching null
                        renderer.openPage(pageIndex).use { page ->
                            val targetW = (page.width * 2).coerceIn(595, 1190)
                            val targetH = ((targetW.toFloat() / page.width.coerceAtLeast(1)) * page.height).toInt().coerceIn(842, 1720)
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

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFFF7F5F0),
        border = BorderStroke(1.dp, colors.cardBorder),
        shadowElevation = 3.dp,
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(595f / 842f)
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            val bmp = bitmap
            if (bmp != null && !bmp.isRecycled) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "${tr(language, "Ukurasa", "Page")} ${pageIndex + 1} / $totalPages",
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
}
