package com.example.soillab.reports.engine

import android.content.Context
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import com.example.soillab.proctor.ProctorUiState
import com.example.soillab.reports.engine.renderers.ProctorReportData
import com.example.soillab.reports.engine.renderers.ProctorReportRenderer
import com.example.soillab.reports.engine.renderers.SieveReportRenderer
import com.example.soillab.sieveanalysis.SieveAnalysisReport
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import javax.inject.Inject
import kotlin.math.max

class PdfReportEngine @Inject constructor(
    private val context: Context
) {

    fun generateSieveReport(report: SieveAnalysisReport, file: File) {
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(
            ReportStyle.PAGE_WIDTH,
            ReportStyle.PAGE_HEIGHT,
            1
        ).create()
        val page = document.startPage(pageInfo)

        val canvas = page.canvas

        // Use standard renderer
        val renderer = SieveReportRenderer(context)
        // Note: You need to fetch 'spec' if available, currently passing null for simplicity in engine
        renderer.draw(canvas, report, null)

        document.finishPage(page)
        writeDocument(document, file)
    }

    fun generateProctorReport(report: ProctorUiState, file: File) {
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(
            ReportStyle.PAGE_WIDTH,
            ReportStyle.PAGE_HEIGHT,
            1
        ).create()
        val page = document.startPage(pageInfo)

        val canvas = page.canvas

        // 1. تحديد مساحة الرسم (تاركا هامش)
        val contentRect = RectF(
            ReportStyle.MARGIN,
            ReportStyle.MARGIN + 40f, // مساحة للعنوان
            (ReportStyle.PAGE_WIDTH - ReportStyle.MARGIN).toFloat(),
            (ReportStyle.PAGE_HEIGHT - ReportStyle.MARGIN).toFloat()
        )

        // 2. رسم العنوان الرئيسي للصفحة
        canvas.drawText(
            "PROCTOR COMPACTION REPORT",
            (ReportStyle.PAGE_WIDTH / 2).toFloat(),
            ReportStyle.MARGIN + 20f,
            ReportStyle.titlePaint
        )

        // 3. تجهيز البيانات (Mapping from Entity to Renderer Format)
        // تحويل نقاط الجدول
        val trialsData = report.points.mapIndexed { index, point ->
            ProctorReportData(
                moisture = String.format(Locale.US, "%.1f", point.moistureContent),
                density = String.format(Locale.US, "%.3f", point.dryDensity)
            )
        }

        // تحويل نقاط الرسم البياني (Normalization)
        // الرسام يتوقع نقاط بين 0 و 1 لرسمها داخل المربع
        // يجب تحديد نطاق (Max Ranges) للرسم:
        // الرطوبة: نفترض الحد الأقصى 25% (أو نأخذ الماكس من النقاط + هامش)
        // الكثافة: نفترض الحد الأقصى 2.5 جم/سم3
        val maxMoisture = if (report.points.isNotEmpty()) max(25.0, report.points.maxOf { it.moistureContent } * 1.2) else 25.0
        val maxDensity = if (report.points.isNotEmpty()) max(2.5, report.points.maxOf { it.dryDensity } * 1.1) else 2.5

        val chartPoints = report.points.map { point ->
            Pair(
                (point.moistureContent / maxMoisture).toFloat(), // X: نسبة الرطوبة
                (point.dryDensity / maxDensity).toFloat()        // Y: الكثافة
            )
        }

        val resultMdd = report.result?.maxDryDensity?.let { String.format(Locale.US, "%.3f", it) } ?: "-"
        val resultOmc = report.result?.optimumMoistureContent?.let { String.format(Locale.US, "%.1f", it) } ?: "-"

        // 4. إنشاء واستدعاء الرسام
        val renderer = ProctorReportRenderer(
            trials = trialsData,
            chartPoints = chartPoints,
            resultMdd = resultMdd,
            resultOmc = resultOmc
        )

        // تمرير ReportStyle (وهو object، لا يحتاج لأقواس ())
        renderer.draw(canvas, contentRect, ReportStyle)

        document.finishPage(page)
        writeDocument(document, file)
    }

    // دالة عامة لإنشاء تقارير نصية بسيطة
    fun generateGenericReport(title: String, content: String, file: File) {
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(
            ReportStyle.PAGE_WIDTH,
            ReportStyle.PAGE_HEIGHT,
            1
        ).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas

        var y = ReportStyle.MARGIN

        // Title
        canvas.drawText(title, (ReportStyle.PAGE_WIDTH / 2).toFloat(), y + 20, ReportStyle.titlePaint)
        y += 50f

        // Content
        val paint = Paint(ReportStyle.bodyPaint)
        val lines = content.split("\n")
        lines.forEach { line ->
            canvas.drawText(line, ReportStyle.MARGIN, y, paint)
            y += 15f
        }

        document.finishPage(page)
        writeDocument(document, file)
    }

    private fun writeDocument(document: PdfDocument, file: File) {
        try {
            document.writeTo(FileOutputStream(file))
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            document.close()
        }
    }
}