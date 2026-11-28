package tz.mengidata.app.data.pdf

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Rect
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Handler
import android.os.Looper
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import java.io.File
import java.util.concurrent.Executors

/**
 * Reliable, Activity-aware Android PrintManager bridge for pre-generated PDF documents.
 * Fixes crashes caused by:
 * 1. Passing Application or non-Activity wrapper contexts into PrintManager.print().
 * 2. Reporting PAGE_COUNT_UNKNOWN or passing null PrintAttributes on strict OEM PrintSpoolers.
 * 3. Closing raw destination FileDescriptors instead of AutoCloseOutputStream.
 * 4. Ignoring specific PageRange selections in onWrite() (renders exact requested pages cleanly).
 */
object PdfPrintHelper {

    private val printExecutor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())

    tailrec fun Context.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext?.findActivity()
        else -> null
    }

    fun printPdfBytes(
        context: Context,
        jobTitle: String,
        pdfBytes: ByteArray,
        onError: ((String) -> Unit)? = null
    ): Boolean {
        if (pdfBytes.isEmpty()) return false
        val activity = context.findActivity()
        if (activity == null || activity.isFinishing || activity.isDestroyed) {
            onError?.invoke("NO_ACTIVITY_CONTEXT")
            return false
        }
        val printManager = activity.getSystemService(Context.PRINT_SERVICE) as? PrintManager
        if (printManager == null) {
            onError?.invoke("PRINT_SERVICE_UNAVAILABLE")
            return false
        }

        val safeTitle = jobTitle.trim().ifBlank { "VaultLedger Document" }
        val tempFile = runCatching {
            val dir = File(activity.cacheDir, "print_jobs").apply { if (!exists()) mkdirs() }
            File(dir, "print_${System.currentTimeMillis()}.pdf").apply {
                writeBytes(pdfBytes)
            }
        }.getOrNull() ?: return false

        val detectedPageCount = runCatching {
            ParcelFileDescriptor.open(tempFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    renderer.pageCount.coerceAtLeast(1)
                }
            }
        }.getOrDefault(1)

        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val fileNameSafe = safeTitle
                    .replace(Regex("[\\\\/:*?\"<>|]"), "_")
                    .take(60)
                    .ifBlank { "VaultLedger_Document" }
                val info = PrintDocumentInfo.Builder("$fileNameSafe.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(detectedPageCount)
                    .build()
                val layoutChanged = oldAttributes != newAttributes
                callback.onLayoutFinished(info, layoutChanged)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor?,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                if (destination == null) {
                    callback.onWriteFailed("Invalid print destination")
                    return
                }
                if (cancellationSignal?.isCanceled == true) {
                    runCatching { destination.close() }
                    callback.onWriteCancelled()
                    return
                }

                printExecutor.execute {
                    try {
                        if (cancellationSignal?.isCanceled == true) {
                            runCatching { destination.close() }
                            mainHandler.post { callback.onWriteCancelled() }
                            return@execute
                        }

                        val requestedIndices = resolveRequestedPages(pages, detectedPageCount)
                        val writesAllPages = requestedIndices.size >= detectedPageCount &&
                            requestedIndices.firstOrNull() == 0 &&
                            requestedIndices.lastOrNull() == detectedPageCount - 1

                        if (writesAllPages) {
                            ParcelFileDescriptor.AutoCloseOutputStream(destination).use { out ->
                                out.write(pdfBytes)
                                out.flush()
                            }
                            val writtenRanges = arrayOf(PageRange(0, (detectedPageCount - 1).coerceAtLeast(0)))
                            mainHandler.post { callback.onWriteFinished(writtenRanges) }
                        } else {
                            writeSubsetPages(tempFile, requestedIndices, destination)
                            val writtenRanges = buildCompactPageRanges(requestedIndices)
                            mainHandler.post { callback.onWriteFinished(writtenRanges) }
                        }
                    } catch (t: Throwable) {
                        runCatching { destination.close() }
                        mainHandler.post {
                            callback.onWriteFailed(t.localizedMessage ?: "Failed to render print pages")
                        }
                    }
                }
            }

            override fun onFinish() {
                super.onFinish()
                printExecutor.execute {
                    runCatching {
                        if (tempFile.exists()) tempFile.delete()
                    }
                }
            }
        }

        val attributes = PrintAttributes.Builder()
            .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
            .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
            .build()

        return try {
            if (Looper.myLooper() == Looper.getMainLooper()) {
                printManager.print(safeTitle, adapter, attributes)
            } else {
                mainHandler.post {
                    runCatching {
                        if (!activity.isFinishing && !activity.isDestroyed) {
                            printManager.print(safeTitle, adapter, attributes)
                        }
                    }.onFailure { err ->
                        onError?.invoke(err.localizedMessage ?: "PRINT_FAILED")
                    }
                }
            }
            true
        } catch (t: Throwable) {
            runCatching { if (tempFile.exists()) tempFile.delete() }
            onError?.invoke(t.localizedMessage ?: "PRINT_FAILED")
            false
        }
    }

    private fun resolveRequestedPages(pages: Array<out PageRange>?, totalPages: Int): List<Int> {
        if (totalPages <= 0) return emptyList()
        if (pages.isNullOrEmpty()) return (0 until totalPages).toList()
        if (pages.any { it == PageRange.ALL_PAGES }) return (0 until totalPages).toList()

        val result = sortedSetOf<Int>()
        pages.forEach { range ->
            val start = range.start.coerceIn(0, totalPages - 1)
            val end = range.end.coerceIn(start, totalPages - 1)
            for (idx in start..end) {
                result += idx
            }
        }
        return if (result.isEmpty()) (0 until totalPages).toList() else result.toList()
    }

    private fun writeSubsetPages(
        sourcePdfFile: File,
        pageIndices: List<Int>,
        destination: ParcelFileDescriptor
    ) {
        val subsetDoc = PdfDocument()
        try {
            ParcelFileDescriptor.open(sourcePdfFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    pageIndices.forEachIndexed { outIndex, srcIndex ->
                        if (srcIndex in 0 until renderer.pageCount) {
                            renderer.openPage(srcIndex).use { srcPage ->
                                val pageW = srcPage.width.coerceAtLeast(595)
                                val pageH = srcPage.height.coerceAtLeast(842)
                                val bmpW = (pageW * 2).coerceAtMost(1488)
                                val bmpH = ((bmpW.toFloat() / pageW) * pageH).toInt().coerceAtMost(2104)
                                val bitmap = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
                                try {
                                    bitmap.eraseColor(Color.WHITE)
                                    srcPage.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
                                    val info = PdfDocument.PageInfo.Builder(pageW, pageH, outIndex + 1).create()
                                    val outPage = subsetDoc.startPage(info)
                                    outPage.canvas.drawBitmap(
                                        bitmap,
                                        null,
                                        Rect(0, 0, pageW, pageH),
                                        null
                                    )
                                    subsetDoc.finishPage(outPage)
                                } finally {
                                    bitmap.recycle()
                                }
                            }
                        }
                    }
                }
            }
            ParcelFileDescriptor.AutoCloseOutputStream(destination).use { out ->
                subsetDoc.writeTo(out)
                out.flush()
            }
        } finally {
            runCatching { subsetDoc.close() }
        }
    }

    private fun buildCompactPageRanges(indices: List<Int>): Array<PageRange> {
        if (indices.isEmpty()) return arrayOf(PageRange.ALL_PAGES)
        val sorted = indices.distinct().sorted()
        val ranges = mutableListOf<PageRange>()
        var start = sorted.first()
        var prev = start
        for (i in 1 until sorted.size) {
            val cur = sorted[i]
            if (cur == prev + 1) {
                prev = cur
            } else {
                ranges += PageRange(start, prev)
                start = cur
                prev = cur
            }
        }
        ranges += PageRange(start, prev)
        return ranges.toTypedArray()
    }
}
