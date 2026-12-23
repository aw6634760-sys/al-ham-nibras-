package com.example.export

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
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
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.example.data.GradedQuestionJson
import com.example.data.db.StudentResultEntity
import com.example.data.formatMarks
import com.example.data.isUrduText
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Generates offline A4 Print/Save-PDF student result reports using Android PrintManager + PdfDocument,
 * plus 1-click Copy / Share plain text summaries.
 */
object ResultExporter {
    private const val PAGE_WIDTH = 595 // A4 points
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 36f

    private val dateFormatter = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())

    fun formatShareText(result: StudentResultEntity): String {
        val questions = GradedQuestionJson.decode(result.questionsJson)
        val pct = String.format(Locale.US, "%.1f", result.percentage)
        return buildString {
            appendLine("Published by Hammad Saleem")
            appendLine("Al-Ham Nibras — Student Result Card")
            appendLine("══════════════════════════════")
            appendLine("School: ${result.schoolName}")
            appendLine("Teacher: ${result.teacherName}")
            appendLine("Subject: ${result.subject} (${result.detectedMedium} Medium)")
            appendLine("Mode: ${result.checkingMode}")
            appendLine("Date: ${dateFormatter.format(Date(result.createdAtMillis))}")
            appendLine("──────────────────────────────")
            appendLine("Student: ${result.studentName}")
            if (result.rollNumber.isNotBlank()) appendLine("Roll No: ${result.rollNumber}")
            appendLine("Sheets: ${result.sheetRangeLabel} (${result.sheetCount})")
            appendLine("Total Marks: ${formatMarks(result.totalMarksAwarded)} / ${formatMarks(result.totalMaxMarks)} ($pct%)")
            appendLine("──────────────────────────────")
            questions.forEach { q ->
                appendLine("${q.questionNumber}  |  ${formatMarks(q.marksAwarded)} / ${formatMarks(q.maxMarks)}")
                if (q.remarks.isNotBlank()) {
                    appendLine("  Note: ${q.remarks}")
                }
            }
            appendLine("══════════════════════════════")
        }
    }

    fun copyToClipboard(context: Context, result: StudentResultEntity) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Al-Ham Nibras Result", formatShareText(result)))
    }

    fun shareResult(context: Context, result: StudentResultEntity) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "${result.studentName} - ${result.subject} Result (Al-Ham Nibras)")
            putExtra(Intent.EXTRA_TEXT, formatShareText(result))
        }
        val chooser = Intent.createChooser(intent, "Share Student Result").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    fun printOrSavePdf(context: Context, result: StudentResultEntity) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val safeName = result.studentName.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "Student" }
        val jobName = "AlHamNibras_${safeName}_${result.subject}"
        val adapter = StudentResultPrintAdapter(result)
        val attrs = PrintAttributes.Builder()
            .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
            .setColorMode(PrintAttributes.COLOR_MODE_COLOR)
            .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
            .build()
        printManager.print(jobName, adapter, attrs)
    }

    private class StudentResultPrintAdapter(
        private val result: StudentResultEntity
    ) : PrintDocumentAdapter() {
        private var pdfBytes: ByteArray? = null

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
            val safeName = result.studentName.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "Student" }
            val doc = buildPdfDocument(result)
            val buffer = java.io.ByteArrayOutputStream()
            doc.writeTo(buffer)
            val pageCount = doc.pages.size
            doc.close()
            pdfBytes = buffer.toByteArray()

            val info = PrintDocumentInfo.Builder("AlHamNibras_${safeName}_Result.pdf")
                .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                .setPageCount(pageCount)
                .build()
            callback.onLayoutFinished(info, true)
        }

        override fun onWrite(
            pages: Array<out PageRange>?,
            destination: ParcelFileDescriptor?,
            cancellationSignal: CancellationSignal?,
            callback: WriteResultCallback
        ) {
            val bytes = pdfBytes
            if (destination == null || bytes == null) {
                callback.onWriteFailed("Failed to generate PDF.")
                return
            }
            runCatching {
                FileOutputStream(destination.fileDescriptor).use { it.write(bytes) }
                callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
            }.onFailure { err ->
                callback.onWriteFailed(err.localizedMessage ?: "PDF write error")
            }
        }
    }

    private fun buildPdfDocument(result: StudentResultEntity): PdfDocument {
        val doc = PdfDocument()
        val questions = GradedQuestionJson.decode(result.questionsJson)
        val emerald = Color.parseColor("#059669")
        val emeraldSoft = Color.parseColor("#ECFDF5")
        val emeraldBorder = Color.parseColor("#A7F3D0")
        val slateDark = Color.parseColor("#0F172A")
        val slateMuted = Color.parseColor("#475569")
        val hairline = Color.parseColor("#E2E8F0")

        var pageNumber = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
        var canvas = page.canvas
        var y = MARGIN

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG)

        // Top credit badge
        textPaint.color = emerald
        textPaint.textSize = 9.5f
        textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        textPaint.textAlign = Paint.Align.CENTER
        canvas.drawText("Published by Hammad Saleem", PAGE_WIDTH / 2f, y + 10f, textPaint)
        y += 22f

        // Header banner
        val bannerRect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 66f)
        bgPaint.color = emerald
        canvas.drawRoundRect(bannerRect, 10f, 10f, bgPaint)

        textPaint.textAlign = Paint.Align.LEFT
        textPaint.color = Color.WHITE
        textPaint.textSize = 19f
        textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        canvas.drawText("Al-Ham Nibras", MARGIN + 16f, y + 28f, textPaint)

        textPaint.textSize = 10.5f
        textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        canvas.drawText("Official Student Assessment Report", MARGIN + 16f, y + 46f, textPaint)

        textPaint.textAlign = Paint.Align.RIGHT
        textPaint.textSize = 10f
        canvas.drawText(result.schoolName, PAGE_WIDTH - MARGIN - 16f, y + 28f, textPaint)
        canvas.drawText("Teacher: ${result.teacherName}", PAGE_WIDTH - MARGIN - 16f, y + 45f, textPaint)
        y += 80f

        // Student summary card
        val cardRect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 84f)
        bgPaint.color = emeraldSoft
        canvas.drawRoundRect(cardRect, 8f, 8f, bgPaint)
        strokePaint.color = emeraldBorder
        canvas.drawRoundRect(cardRect, 8f, 8f, strokePaint)

        textPaint.textAlign = Paint.Align.LEFT
        textPaint.color = slateDark
        textPaint.textSize = 15f
        textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        canvas.drawText(result.studentName, MARGIN + 14f, y + 24f, textPaint)

        textPaint.textSize = 10f
        textPaint.color = slateMuted
        textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        val rollText = if (result.rollNumber.isNotBlank()) "Roll No: ${result.rollNumber}  •  " else ""
        canvas.drawText("${rollText}${result.sheetRangeLabel} (${result.sheetCount} sheets)", MARGIN + 14f, y + 42f, textPaint)
        canvas.drawText("Subject: ${result.subject}  •  Medium: ${result.detectedMedium}", MARGIN + 14f, y + 57f, textPaint)
        canvas.drawText("Mode: ${result.checkingMode}  •  ${dateFormatter.format(Date(result.createdAtMillis))}", MARGIN + 14f, y + 72f, textPaint)

        // Score badge on right
        val scoreRect = RectF(PAGE_WIDTH - MARGIN - 118f, y + 14f, PAGE_WIDTH - MARGIN - 14f, y + 70f)
        bgPaint.color = Color.WHITE
        canvas.drawRoundRect(scoreRect, 8f, 8f, bgPaint)
        strokePaint.color = emerald
        canvas.drawRoundRect(scoreRect, 8f, 8f, strokePaint)

        textPaint.textAlign = Paint.Align.CENTER
        val scoreCenterX = (scoreRect.left + scoreRect.right) / 2f
        textPaint.color = emerald
        textPaint.textSize = 16f
        textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        canvas.drawText(
            "${formatMarks(result.totalMarksAwarded)} / ${formatMarks(result.totalMaxMarks)}",
            scoreCenterX,
            y + 39f,
            textPaint
        )
        textPaint.textSize = 11f
        textPaint.color = slateDark
        canvas.drawText("${String.format(Locale.US, "%.1f", result.percentage)}%", scoreCenterX, y + 57f, textPaint)
        y += 102f

        // Table Header
        val colQWidth = 68f
        val colMarksWidth = 74f
        val contentWidth = PAGE_WIDTH - MARGIN * 2
        val colNotesWidth = contentWidth - colQWidth - colMarksWidth

        fun drawTableHeader() {
            val hRect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 26f)
            bgPaint.color = slateDark
            canvas.drawRoundRect(hRect, 4f, 4f, bgPaint)
            textPaint.color = Color.WHITE
            textPaint.textSize = 9.5f
            textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textPaint.textAlign = Paint.Align.LEFT
            canvas.drawText("Question #", MARGIN + 8f, y + 17f, textPaint)
            canvas.drawText("Marks", MARGIN + colQWidth + 8f, y + 17f, textPaint)
            canvas.drawText("Concise Mistake / Deduction Note", MARGIN + colQWidth + colMarksWidth + 8f, y + 17f, textPaint)
            y += 28f
        }

        drawTableHeader()

        val noteTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = slateMuted
            textSize = 9.5f
        }

        questions.forEachIndexed { idx, q ->
            val note = q.remarks.ifBlank { "No mistake noted." }
            val staticLayout = StaticLayout.Builder
                .obtain(note, 0, note.length, noteTextPaint, (colNotesWidth - 16f).toInt().coerceAtLeast(80))
                .setAlignment(if (isUrduText(note)) Layout.Alignment.ALIGN_OPPOSITE else Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(2f, 1.05f)
                .build()
            val rowHeight = maxOf(30f, staticLayout.height + 14f)

            if (y + rowHeight > PAGE_HEIGHT - MARGIN - 28f) {
                doc.finishPage(page)
                pageNumber++
                page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                canvas = page.canvas
                y = MARGIN
                drawTableHeader()
            }

            if (idx % 2 == 1) {
                bgPaint.color = Color.parseColor("#F8FAFC")
                canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + rowHeight, bgPaint)
            }
            strokePaint.color = hairline
            canvas.drawLine(MARGIN, y + rowHeight, PAGE_WIDTH - MARGIN, y + rowHeight, strokePaint)

            textPaint.textAlign = Paint.Align.LEFT
            textPaint.color = slateDark
            textPaint.textSize = 10f
            textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            canvas.drawText(q.questionNumber, MARGIN + 8f, y + 18f, textPaint)

            textPaint.color = emerald
            canvas.drawText(
                "${formatMarks(q.marksAwarded)} / ${formatMarks(q.maxMarks)}",
                MARGIN + colQWidth + 8f,
                y + 18f,
                textPaint
            )

            canvas.save()
            canvas.translate(MARGIN + colQWidth + colMarksWidth + 8f, y + 7f)
            staticLayout.draw(canvas)
            canvas.restore()

            y += rowHeight
        }

        // Footer
        textPaint.textAlign = Paint.Align.CENTER
        textPaint.color = slateMuted
        textPaint.textSize = 8.5f
        textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        canvas.drawText(
            "Generated offline by Al-Ham Nibras  •  Published by Hammad Saleem  •  Page $pageNumber",
            PAGE_WIDTH / 2f,
            PAGE_HEIGHT - 18f,
            textPaint
        )

        doc.finishPage(page)
        return doc
    }
}
