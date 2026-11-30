package com.example.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.print.pdf.PrintedPdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.getSystemService
import com.example.model.ExtractedReport
import java.io.FileOutputStream
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ReportExportHelper {

    fun copyToClipboard(context: Context, label: String, text: String) {
        val clipboard = context.getSystemService<ClipboardManager>() ?: return
        val clip = ClipData.newPlainText(label, text)
        clipboard.setPrimaryClip(clip)
    }

    fun formatExtractedReportAsText(report: ExtractedReport): String {
        return buildString {
            appendLine("${report.documentTitle} (${report.documentType})")
            if (report.summaryNote.isNotBlank()) {
                appendLine(report.summaryNote)
            }
            appendLine()
            if (report.entities.isNotEmpty()) {
                appendLine("KEY ENTITIES")
                report.entities.forEach { appendLine("- ${it.label} [${it.category}]: ${it.value}") }
                appendLine()
            }
            if (report.dates.isNotEmpty()) {
                appendLine("DATES")
                report.dates.forEach { appendLine("- ${it.event}: ${it.date}") }
                appendLine()
            }
            if (report.metrics.isNotEmpty()) {
                appendLine("METRICS & TOTALS")
                report.metrics.forEach {
                    val unitSuffix = if (it.unit.isNotBlank()) " ${it.unit}" else ""
                    appendLine("- ${it.label}: ${it.value}$unitSuffix")
                }
                appendLine()
            }
            if (report.lineItems.isNotEmpty()) {
                appendLine("LINE ITEMS")
                report.lineItems.forEach {
                    appendLine("- ${it.description} | Qty: ${it.quantity} | Amount: ${it.amount}")
                }
                appendLine()
            }
            if (report.missingOrUnclearFields.isNotEmpty()) {
                appendLine("MISSING OR UNCLEAR FIELDS (NOT GUESSED)")
                report.missingOrUnclearFields.forEach { appendLine("- $it") }
            }
        }.trim()
    }

    fun formatTimestamp(epochMillis: Long): String {
        val formatter = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())
        return formatter.format(Date(epochMillis))
    }

    fun printOrSavePdf(
        context: Context,
        title: String,
        modeLabel: String,
        timestampText: String,
        bodyText: String
    ) {
        val printManager = context.getSystemService<PrintManager>() ?: return
        val safeTitle = title.ifBlank { "Vaeloris Report" }.take(48)
        val jobName = "Vaeloris - $safeTitle"
        val adapter = VaelorisPdfPrintAdapter(
            context = context,
            title = safeTitle,
            modeLabel = modeLabel,
            timestampText = timestampText,
            bodyText = bodyText
        )
        printManager.print(jobName, adapter, PrintAttributes.Builder().build())
    }
}

private class VaelorisPdfPrintAdapter(
    private val context: Context,
    private val title: String,
    private val modeLabel: String,
    private val timestampText: String,
    private val bodyText: String
) : PrintDocumentAdapter() {

    private var printAttributes: PrintAttributes? = null
    private var pageChunks: List<String> = emptyList()

    override fun onLayout(
        oldAttributes: PrintAttributes?,
        newAttributes: PrintAttributes,
        cancellationSignal: CancellationSignal?,
        callback: LayoutResultCallback,
        extras: Bundle?
    ) {
        if (cancellationSignal?.isCanceled == true) {
            callback.onLayoutCancelled()
            return
        }
        printAttributes = newAttributes

        val pdfTemp = PrintedPdfDocument(context, newAttributes)
        val pageWidth = pdfTemp.pageWidth
        val pageHeight = pdfTemp.pageHeight
        pdfTemp.close()

        pageChunks = paginateText(pageWidth, pageHeight)
        val info = PrintDocumentInfo.Builder("Vaeloris_Report.pdf")
            .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
            .setPageCount(pageChunks.size.coerceAtLeast(1))
            .build()
        callback.onLayoutFinished(info, true)
    }

    override fun onWrite(
        pages: Array<out PageRange>,
        destination: ParcelFileDescriptor,
        cancellationSignal: CancellationSignal?,
        callback: WriteResultCallback
    ) {
        val attrs = printAttributes ?: return
        val pdfDocument = PrintedPdfDocument(context, attrs)

        try {
            val totalPages = pageChunks.size.coerceAtLeast(1)
            for (pageIndex in 0 until totalPages) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onWriteCancelled()
                    pdfDocument.close()
                    return
                }
                val pageInfo = PdfDocument.PageInfo.Builder(
                    pdfDocument.pageWidth,
                    pdfDocument.pageHeight,
                    pageIndex
                ).create()
                val page = pdfDocument.startPage(pageInfo)
                drawPage(
                    canvas = page.canvas,
                    pageWidth = pageInfo.pageWidth,
                    pageHeight = pageInfo.pageHeight,
                    pageIndex = pageIndex,
                    totalPages = totalPages,
                    content = pageChunks.getOrElse(pageIndex) { "" }
                )
                pdfDocument.finishPage(page)
            }

            FileOutputStream(destination.fileDescriptor).use { out ->
                pdfDocument.writeTo(out)
            }
            callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
        } catch (e: IOException) {
            callback.onWriteFailed(e.message)
        } finally {
            pdfDocument.close()
        }
    }

    private fun paginateText(pageWidth: Int, pageHeight: Int): List<String> {
        val contentWidth = (pageWidth - MARGIN_H * 2).coerceAtLeast(200)
        val bodyPaint = createBodyPaint()
        val lines = bodyText.replace("\r\n", "\n").split("\n")
        val pages = mutableListOf<String>()
        val currentPage = StringBuilder()

        var availableHeight = (pageHeight - FIRST_PAGE_TOP - MARGIN_BOTTOM).toFloat()
        for (rawLine in lines) {
            val candidate = if (currentPage.isEmpty()) rawLine else "${currentPage}\n$rawLine"
            val layout = StaticLayout.Builder
                .obtain(candidate, 0, candidate.length, bodyPaint, contentWidth)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(2f, 1.15f)
                .build()

            if (layout.height > availableHeight && currentPage.isNotEmpty()) {
                pages.add(currentPage.toString())
                currentPage.clear()
                currentPage.append(rawLine)
                availableHeight = (pageHeight - NEXT_PAGE_TOP - MARGIN_BOTTOM).toFloat()
            } else {
                if (currentPage.isNotEmpty()) currentPage.append('\n')
                currentPage.append(rawLine)
            }
        }
        if (currentPage.isNotEmpty() || pages.isEmpty()) {
            pages.add(currentPage.toString())
        }
        return pages
    }

    private fun drawPage(
        canvas: Canvas,
        pageWidth: Int,
        pageHeight: Int,
        pageIndex: Int,
        totalPages: Int,
        content: String
    ) {
        val contentWidth = (pageWidth - MARGIN_H * 2).coerceAtLeast(200)
        var yCursor = 36f

        if (pageIndex == 0) {
            val headerBgPaint = Paint().apply {
                color = Color.parseColor("#070B12")
                style = Paint.Style.FILL
            }
            canvas.drawRect(0f, 0f, pageWidth.toFloat(), 98f, headerBgPaint)

            val accentPaint = Paint().apply {
                color = Color.parseColor("#00E5FF")
                style = Paint.Style.FILL
            }
            canvas.drawRect(0f, 94f, pageWidth.toFloat(), 98f, accentPaint)

            val brandPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#00E5FF")
                textSize = 14f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                letterSpacing = 0.14f
            }
            canvas.drawText("VAELORIS INTELLIGENCE REPORT", MARGIN_H.toFloat(), 32f, brandPaint)

            val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 15f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            canvas.drawText(title, MARGIN_H.toFloat(), 58f, titlePaint)

            val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#94A3B8")
                textSize = 9.5f
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
            }
            canvas.drawText(
                "MODE: ${modeLabel.uppercase(Locale.US)}   |   GENERATED: $timestampText",
                MARGIN_H.toFloat(),
                78f,
                metaPaint
            )
            yCursor = FIRST_PAGE_TOP.toFloat()
        } else {
            val runningHeaderPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#64748B")
                textSize = 9f
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
            }
            canvas.drawText("VAELORIS  •  $title", MARGIN_H.toFloat(), 32f, runningHeaderPaint)
            yCursor = NEXT_PAGE_TOP.toFloat()
        }

        val bodyPaint = createBodyPaint()
        val staticLayout = StaticLayout.Builder
            .obtain(content, 0, content.length, bodyPaint, contentWidth)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(2f, 1.15f)
            .build()

        canvas.save()
        canvas.translate(MARGIN_H.toFloat(), yCursor)
        staticLayout.draw(canvas)
        canvas.restore()

        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 8.5f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
        }
        canvas.drawText(
            "Vaeloris AI-Powered Data Extraction, Summarization, Analysis & Modeling",
            MARGIN_H.toFloat(),
            (pageHeight - 22).toFloat(),
            footerPaint
        )
        canvas.drawText(
            "Page ${pageIndex + 1} of $totalPages",
            (pageWidth - MARGIN_H - 64).toFloat(),
            (pageHeight - 22).toFloat(),
            footerPaint
        )
    }

    private fun createBodyPaint(): TextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#0F172A")
        textSize = 10.5f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }

    companion object {
        private const val MARGIN_H = 36
        private const val FIRST_PAGE_TOP = 120
        private const val NEXT_PAGE_TOP = 54
        private const val MARGIN_BOTTOM = 44
    }
}
