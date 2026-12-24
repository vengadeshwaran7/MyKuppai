package com.example.ui

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.model.DispatchReport
import com.example.model.PublicDustbin
import com.example.model.ReportStatus
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object WardPdfReportGenerator {

    fun generateAndShareMonthlyReport(
        context: Context,
        wardLabel: String,
        reports: List<DispatchReport>,
        dustbins: List<PublicDustbin>,
        totalEcoPoints: Long
    ): Boolean {
        return runCatching {
            val totalReports = reports.size
            val resolved = reports.count { ReportStatus.fromRaw(it.status).normalized() == ReportStatus.CLEANED }
            val open = totalReports - resolved
            val overflowingBins = dustbins.count { it.status.equals("OVERFLOWING", ignoreCase = true) }
            val overdue = reports.count { ReportSlaHelper.isOverdue(it) }
            val pct = if (totalReports == 0) 0 else ((resolved * 100f) / totalReports).toInt()
            val generatedAt = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date())

            val pdf = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
            val page = pdf.startPage(pageInfo)
            val canvas = page.canvas

            val headerPaint = Paint().apply { color = Color.parseColor("#0F766E") }
            canvas.drawRect(0f, 0f, 595f, 110f, headerPaint)

            val titlePaint = Paint().apply {
                color = Color.WHITE
                textSize = 22f
                isFakeBoldText = true
                isAntiAlias = true
            }
            val subPaint = Paint().apply {
                color = Color.parseColor("#CCFBF1")
                textSize = 12f
                isAntiAlias = true
            }
            canvas.drawText("NammaKuppai — Monthly Ward Cleanliness Report", 36f, 50f, titlePaint)
            canvas.drawText("Area: $wardLabel   |   Generated: $generatedAt", 36f, 80f, subPaint)

            val labelPaint = Paint().apply {
                color = Color.parseColor("#334155")
                textSize = 13f
                isAntiAlias = true
            }
            val valuePaint = Paint().apply {
                color = Color.parseColor("#0F172A")
                textSize = 20f
                isFakeBoldText = true
                isAntiAlias = true
            }
            val boxPaint = Paint().apply {
                color = Color.parseColor("#F1F5F9")
                style = Paint.Style.FILL
            }

            fun drawKpiBox(x: Float, y: Float, label: String, value: String) {
                canvas.drawRoundRect(x, y, x + 250f, y + 78f, 12f, 12f, boxPaint)
                canvas.drawText(label, x + 16f, y + 28f, labelPaint)
                canvas.drawText(value, x + 16f, y + 58f, valuePaint)
            }

            drawKpiBox(36f, 140f, "Total Civic Reports", "$totalReports")
            drawKpiBox(309f, 140f, "Resolved Cleanups", "$resolved ($pct%)")
            drawKpiBox(36f, 236f, "Open / Pending Tickets", "$open")
            drawKpiBox(309f, 236f, "SLA Overdue Tickets", "$overdue")
            drawKpiBox(36f, 332f, "Active Public Dustbins", "${dustbins.size}")
            drawKpiBox(309f, 332f, "Overflowing Bins", "$overflowingBins")
            drawKpiBox(36f, 428f, "Eco-Points Recorded", "$totalEcoPoints")
            drawKpiBox(309f, 428f, "Compliance Framework", "SWM Rules 2026")

            val footerPaint = Paint().apply {
                color = Color.parseColor("#475569")
                textSize = 11f
                isAntiAlias = true
            }
            canvas.drawText(
                "Compiled dynamically from live NammaKuppai citizen reports, dustbin status, and verified cleanup records.",
                36f,
                550f,
                footerPaint
            )
            canvas.drawText("Made in Tamil Nadu, India • For Ward / Municipal Review", 36f, 574f, footerPaint)

            pdf.finishPage(page)

            val outFile = File(context.cacheDir, "NammaKuppai_Ward_Report_${System.currentTimeMillis()}.pdf")
            FileOutputStream(outFile).use { pdf.writeTo(it) }
            pdf.close()

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "NammaKuppai Ward Cleanliness Report — $wardLabel")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Share Ward PDF Report"))
            true
        }.getOrDefault(false)
    }
}
