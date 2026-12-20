package com.example.export

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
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
import androidx.core.content.FileProvider
import com.example.data.BarkhadleSeedData
import com.example.data.ExamResult
import com.example.data.PaymentRecord
import com.example.data.Student
import com.example.data.computeLetterGrade
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

object PdfExportHelper {

    private val NAVY = Color.rgb(15, 35, 66)
    private val EMERALD = Color.rgb(11, 77, 54)
    private val GOLD = Color.rgb(212, 175, 55)
    private val GOLD_BG = Color.rgb(251, 246, 227)
    private val SLATE = Color.rgb(71, 85, 105)

    fun exportStudentIdCardsPdf(
        context: Context,
        students: List<Student>,
        academicYear: String,
    ): File {
        val doc = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val cardsPerPage = 6
        val cardW = 262f
        val cardH = 165f
        val marginX = 24f
        val marginY = 48f
        val gapX = 22f
        val gapY = 20f

        val chunks = students.ifEmpty { emptyList() }.chunked(cardsPerPage)
        chunks.forEachIndexed { pageIndex, pageStudents ->
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageIndex + 1).create()
            val page = doc.startPage(pageInfo)
            val c = page.canvas
            c.drawColor(Color.WHITE)

            val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = EMERALD
                textSize = 11f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            c.drawText("${BarkhadleSeedData.SCHOOL_NAME} — Student ID Cards ($academicYear)  •  Page ${pageIndex + 1}/${chunks.size}", marginX, 28f, headerPaint)

            pageStudents.forEachIndexed { i, student ->
                val col = i % 2
                val row = i / 2
                val left = marginX + col * (cardW + gapX)
                val top = marginY + row * (cardH + gapY)
                drawIdCard(c, student, left, top, cardW, cardH, academicYear)
            }
            doc.finishPage(page)
        }
        return savePdf(context, doc, "BARKHADLE_STUDENT_ID_CARDS.pdf")
    }

    private fun drawIdCard(
        c: Canvas,
        s: Student,
        left: Float,
        top: Float,
        w: Float,
        h: Float,
        academicYear: String,
    ) {
        val rect = RectF(left, top, left + w, top + h)
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = EMERALD
            style = Paint.Style.STROKE
            strokeWidth = 1.5f
        }
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        c.drawRoundRect(rect, 10f, 10f, bgPaint)
        c.drawRoundRect(rect, 10f, 10f, borderPaint)

        // Header band
        val band = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = EMERALD }
        c.drawRoundRect(RectF(left, top, left + w, top + 34f), 10f, 10f, band)
        c.drawRect(left, top + 20f, left + w, top + 34f, band)
        val goldLine = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = GOLD }
        c.drawRect(left, top + 34f, left + w, top + 37f, goldLine)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        c.drawText(BarkhadleSeedData.SCHOOL_NAME, left + 10f, top + 16f, titlePaint)
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = GOLD_BG
            textSize = 7f
        }
        c.drawText("OFFICIAL STUDENT IDENTITY CARD  •  $academicYear", left + 10f, top + 28f, subPaint)

        // Avatar initials box
        val avPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = GOLD_BG }
        val avRect = RectF(left + 12f, top + 48f, left + 62f, top + 106f)
        c.drawRoundRect(avRect, 6f, 6f, avPaint)
        c.drawRoundRect(avRect, 6f, 6f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = GOLD; style = Paint.Style.STROKE; strokeWidth = 1f
        })
        val initials = s.fullName.split(" ").filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }
        val initPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = EMERALD; textSize = 18f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        c.drawText(initials, avRect.centerX(), avRect.centerY() + 6f, initPaint)

        // Details
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = SLATE; textSize = 7f }
        val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = NAVY; textSize = 9.5f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val textX = left + 70f
        c.drawText("NAME", textX, top + 56f, labelPaint)
        c.drawText(s.fullName.take(26), textX, top + 67f, valPaint)
        c.drawText("STUDENT ID", textX, top + 82f, labelPaint)
        c.drawText(s.studentId, textX, top + 93f, valPaint)
        c.drawText("CLASS & GENDER", textX, top + 108f, labelPaint)
        c.drawText("${s.className}  •  ${s.gender}", textX, top + 119f, valPaint)
        c.drawText("PARENT PHONE", textX, top + 134f, labelPaint)
        c.drawText(s.parentPhone, textX, top + 145f, valPaint)

        // QR Code
        val qrBmp = QrCodeGenerator.generateBitmap("BPS|${s.studentId}|${s.fullName.take(20)}|${s.className}", 120)
        val qrRect = RectF(left + w - 58f, top + h - 58f, left + w - 10f, top + h - 10f)
        c.drawBitmap(qrBmp, null, qrRect, null)
    }

    fun exportPaymentReceiptPdf(context: Context, payment: PaymentRecord): File {
        val doc = PdfDocument()
        val page = doc.startPage(PdfDocument.PageInfo.Builder(595, 420, 1).create())
        val c = page.canvas
        c.drawColor(Color.WHITE)

        c.drawRect(0f, 0f, 595f, 72f, Paint().apply { color = EMERALD })
        c.drawRect(0f, 72f, 595f, 77f, Paint().apply { color = GOLD })

        c.drawText(BarkhadleSeedData.SCHOOL_NAME, 32f, 34f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE; textSize = 18f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        })
        c.drawText("OFFICIAL FEE PAYMENT RECEIPT", 32f, 56f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = GOLD_BG; textSize = 11f
        })

        val label = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = SLATE; textSize = 11f }
        val bold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = NAVY; textSize = 13f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val rows = listOf(
            "Receipt Number" to payment.receiptNumber,
            "Student ID" to payment.studentId,
            "Student Name" to payment.studentName,
            "Class / Grade" to payment.className,
            "Payment Date" to payment.paymentDate,
            "Payment Method" to payment.paymentMethod.replace("_", " "),
            "Received By" to payment.receivedBy,
            "Description" to payment.description.ifBlank { "Tuition & School Fees" },
        )
        var y = 116f
        rows.forEach { (k, v) ->
            c.drawText(k, 36f, y, label)
            c.drawText(v, 210f, y, bold)
            c.drawLine(36f, y + 8f, 559f, y + 8f, Paint().apply { color = Color.rgb(226, 232, 240) })
            y += 28f
        }
        val box = RectF(36f, y + 6f, 559f, y + 52f)
        c.drawRoundRect(box, 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = GOLD_BG })
        c.drawText("TOTAL AMOUNT PAID", 52f, y + 34f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = EMERALD; textSize = 13f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        })
        c.drawText("$${String.format("%.2f", payment.amount)}", 540f, y + 35f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = EMERALD; textSize = 20f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        })

        doc.finishPage(page)
        return savePdf(context, doc, "RECEIPT_${payment.receiptNumber}.pdf")
    }

    fun exportReportCardPdf(
        context: Context,
        student: Student,
        examTitle: String,
        results: List<ExamResult>,
        academicYear: String,
    ): File {
        val doc = PdfDocument()
        val page = doc.startPage(PdfDocument.PageInfo.Builder(595, 842, 1).create())
        val c = page.canvas
        c.drawColor(Color.WHITE)

        c.drawRect(0f, 0f, 595f, 84f, Paint().apply { color = EMERALD })
        c.drawRect(0f, 84f, 595f, 89f, Paint().apply { color = GOLD })
        c.drawText(BarkhadleSeedData.SCHOOL_NAME, 32f, 38f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE; textSize = 18f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        })
        c.drawText("ACADEMIC REPORT CARD  •  $examTitle  •  $academicYear", 32f, 62f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = GOLD_BG; textSize = 11f
        })

        val bold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = NAVY; textSize = 12f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        c.drawText("Student: ${student.fullName} (${student.studentId})", 32f, 120f, bold)
        c.drawText("Class: ${student.className}    Gender: ${student.gender}", 32f, 140f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = SLATE; textSize = 11f
        })

        var y = 176f
        c.drawRect(32f, y - 18f, 563f, y + 10f, Paint().apply { color = EMERALD })
        val th = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE; textSize = 11f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        c.drawText("SUBJECT", 42f, y, th)
        c.drawText("MARKS", 300f, y, th)
        c.drawText("MAX", 380f, y, th)
        c.drawText("GRADE", 460f, y, th)
        y += 30f

        var totalObtained = 0.0
        var totalMax = 0.0
        val td = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = NAVY; textSize = 11f }
        results.forEachIndexed { idx, res ->
            if (idx % 2 == 1) c.drawRect(32f, y - 16f, 563f, y + 8f, Paint().apply { color = GOLD_BG })
            c.drawText(res.subjectName, 42f, y, td)
            c.drawText(String.format("%.1f", res.marksObtained), 300f, y, td)
            c.drawText(String.format("%.0f", res.maxMarks), 380f, y, td)
            c.drawText(res.grade, 460f, y, bold)
            totalObtained += res.marksObtained
            totalMax += res.maxMarks
            y += 26f
        }
        val pct = if (totalMax > 0) (totalObtained / totalMax) * 100.0 else 0.0
        val overallGrade = computeLetterGrade(totalObtained, totalMax)
        c.drawRect(32f, y + 4f, 563f, y + 40f, Paint().apply { color = EMERALD })
        c.drawText("TOTAL: ${String.format("%.1f", totalObtained)} / ${String.format("%.0f", totalMax)}", 42f, y + 26f, th)
        c.drawText("AVG: ${String.format("%.1f%%", pct)}   GRADE: $overallGrade", 340f, y + 26f, th)

        doc.finishPage(page)
        return savePdf(context, doc, "REPORT_CARD_${student.studentId}.pdf")
    }

    private fun savePdf(context: Context, doc: PdfDocument, fileName: String): File {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, fileName)
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        return file
    }

    fun printPdfFile(context: Context, pdfFile: File, jobName: String) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback?,
                extras: Bundle?,
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback?.onLayoutCancelled(); return
                }
                val info = PrintDocumentInfo.Builder(pdfFile.name)
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .build()
                callback?.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor?,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback?,
            ) {
                try {
                    FileInputStream(pdfFile).use { input ->
                        FileOutputStream(destination?.fileDescriptor).use { output ->
                            input.copyTo(output)
                        }
                    }
                    callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback?.onWriteFailed(e.message)
                }
            }
        }
        printManager.print(jobName, adapter, null)
    }

    fun shareFile(context: Context, file: File, mimeType: String, title: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, title))
    }

    fun exportCsvFile(context: Context, fileName: String, header: List<String>, rows: List<List<String>>): File {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, fileName)
        fun csvCell(s: String): String {
            val escaped = s.replace("\"", "\"\"")
            return "\"$escaped\""
        }
        file.outputStream().bufferedWriter(Charsets.UTF_8).use { w ->
            // UTF-8 BOM for clean Excel compatibility
            w.write("\uFEFF")
            w.write(header.joinToString(",") { csvCell(it) })
            w.newLine()
            rows.forEach { row ->
                w.write(row.joinToString(",") { csvCell(it) })
                w.newLine()
            }
        }
        return file
    }
}
