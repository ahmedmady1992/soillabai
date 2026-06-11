
package com.example.soillab.reports

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import com.example.soillab.R
import com.example.soillab.consolidation.ConsolidationResult
import com.example.soillab.consolidation.ConsolidationTestWithDetails
import com.example.soillab.project.Project
import java.util.*

object ConsolidationReportRenderer : ReportRenderer() {

    fun createPdf(
        context: Context,
        report: ConsolidationTestWithDetails,
        project: Project?
    ) {
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas

        val textPaint = createTextPaint()
        val headerPaint = createHeaderPaint()

        // 1. Header
        drawHeader(canvas, "One-Dimensional Consolidation Test")

        // 2. Project Info
        var yPos = 120f
        drawProjectInfo(canvas, project, yPos, context)
        yPos += 80

        // 3. Test Info
        drawSectionHeader(canvas, context.getString(R.string.project_identifiers), yPos)
        yPos += 20f
        drawTextPair(canvas, context.getString(R.string.borehole_name_label), report.test.testInfo.boreholeNo, 40f, 300f, yPos, textPaint)
        yPos += 20f
        drawTextPair(canvas, context.getString(R.string.sample_no), report.test.testInfo.sampleNo, 40f, 300f, yPos, textPaint)
        yPos += 20f
        drawTextPair(canvas, context.getString(R.string.test_date), report.test.testInfo.testDate, 40f, 300f, yPos, textPaint)

        // 4. Sample Parameters
        yPos += 40f
        drawSectionHeader(canvas, "Sample Parameters", yPos)
        yPos += 20f
        drawTextPair(canvas, "Diameter", "${report.test.data.sampleDiameter} mm", 40f, 250f, yPos, textPaint)
        drawTextPair(canvas, "Height", "${report.test.data.sampleHeight} mm", 300f, 450f, yPos, textPaint)
        yPos += 20f
        drawTextPair(canvas, "Specific Gravity", report.test.data.specificGravity, 40f, 250f, yPos, textPaint)
        drawTextPair(canvas, "Initial Moisture", "${report.test.data.initialMoisture}%", 300f, 450f, yPos, textPaint)
        yPos += 20f
        drawTextPair(canvas, "Final Moisture", "${report.test.data.finalMoisture}%", 40f, 250f, yPos, textPaint)


        // 5. Readings Data
        yPos += 40f
        drawSectionHeader(canvas, "Consolidation Readings", yPos)
        yPos += 25f
        canvas.drawText("Pressure (kPa)", 40f, yPos, headerPaint)
        canvas.drawText("Final Dial Reading (mm)", 250f, yPos, headerPaint)
        yPos += 5
        canvas.drawLine(40f, yPos, PAGE_WIDTH - 40f, yPos, textPaint)
        yPos += 15

        report.readings.forEach { reading ->
            canvas.drawText(reading.pressure, 40f, yPos, textPaint)
            canvas.drawText(reading.finalDialReading, 250f, yPos, textPaint)
            yPos += 20f
        }


        // 6. Final Result
        yPos += 25f
        report.result?.let {
             drawSectionHeader(canvas, context.getString(R.string.analysis_results), yPos)
            yPos += 20
            val resultPaint = Paint(createTextPaint()).apply { textSize = 16f }
            drawConsolidationResult(canvas, it, yPos, resultPaint, textPaint)
        }


        document.finishPage(page)
        saveAndOpenFile(context, document, "Consolidation_Report_${report.test.testId.substring(0, 5)}.pdf")
    }

    private fun drawConsolidationResult(canvas: Canvas, result: ConsolidationResult, startY: Float, resultPaint: Paint, textPaint: Paint){
        var yPos = startY
        drawTextPair(canvas, "Initial Void Ratio (e₀)", String.format(Locale.US, "%.3f", result.initialVoidRatio), 40f, 400f, yPos, resultPaint)
        yPos += 25f
        drawTextPair(canvas, "Preconsolidation Pressure (Pc)", "${String.format(Locale.US, "%.1f", result.preconsolidationPressure)} kPa", 40f, 400f, yPos, resultPaint)
        yPos += 25f
        drawTextPair(canvas, "Compression Index (Cc)", String.format(Locale.US, "%.3f", result.compressionIndex), 40f, 400f, yPos, textPaint)
        yPos += 20f
        drawTextPair(canvas, "Recompression Index (Cr)", String.format(Locale.US, "%.3f", result.recompressionIndex), 40f, 400f, yPos, textPaint)
    }
}
