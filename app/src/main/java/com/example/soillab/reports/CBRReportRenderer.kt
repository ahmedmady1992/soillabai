
package com.example.soillab.reports

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.pdf.PdfDocument
import com.example.soillab.R
import com.example.soillab.cbr.CBRCalculationResult
import com.example.soillab.cbr.CBRReport
import com.example.soillab.project.Project
import java.util.*

object CBRReportRenderer : ReportRenderer() {

    fun createPdf(
        context: Context,
        report: CBRReport,
        project: Project?,
        chartBitmap: Bitmap?
    ) {
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas

        val textPaint = createTextPaint()
        val headerPaint = createHeaderPaint()

        // 1. Header
        drawHeader(canvas, "California Bearing Ratio (CBR) Test")

        // 2. Project Info
        var yPos = 120f
        drawProjectInfo(canvas, project, yPos, context)
        yPos += 80

        // 3. Test Info
        drawSectionHeader(canvas, context.getString(R.string.project_identifiers), yPos)
        yPos += 20f
        drawTextPair(canvas, context.getString(R.string.borehole_name_label), report.testParameters.testInfo.boreholeNo, 40f, 300f, yPos, textPaint)
        yPos += 20f
        drawTextPair(canvas, context.getString(R.string.sample_no), report.testParameters.testInfo.sampleNo, 40f, 300f, yPos, textPaint)
        yPos += 20f
        drawTextPair(canvas, context.getString(R.string.test_date), report.testParameters.testInfo.testDate, 40f, 300f, yPos, textPaint)
        yPos += 20f
        drawTextPair(canvas, "Test Purpose", report.testParameters.testPurpose.name, 40f, 300f, yPos, textPaint)


        // 4. Test Parameters
        yPos += 40f
        drawSectionHeader(canvas, "Test Parameters", yPos)
        yPos += 20f
        drawTextPair(canvas, "Dry Density", "${report.testParameters.dryDensity} g/cm³", 40f, 250f, yPos, textPaint)
        drawTextPair(canvas, "Moisture Content", "${report.testParameters.moistureContent}%", 300f, 450f, yPos, textPaint)
        yPos += 20f
        drawTextPair(canvas, "Surcharge", "${report.testParameters.surchargeWeight} kg", 40f, 250f, yPos, textPaint)
        drawTextPair(canvas, "Soaking Time", "${report.testParameters.soakingTime} days", 300f, 450f, yPos, textPaint)

        // 5. Chart
        yPos += 40f
        chartBitmap?.let {
            val aspectRatio = it.width.toFloat() / it.height.toFloat()
            val chartWidth = PAGE_WIDTH - 80
            val chartHeight = (chartWidth / aspectRatio).toInt()
            val destRect = Rect(40, yPos.toInt(), 40 + chartWidth, yPos.toInt() + chartHeight)
            canvas.drawBitmap(it, null, destRect, null)
            yPos += chartHeight + 20
        }


        // 6. Results
        report.result?.let {
            drawSectionHeader(canvas, "Results", yPos)
            yPos += 20f
            drawResult(canvas, it, yPos)
        }


        document.finishPage(page)
        saveAndOpenFile(context, document, "CBR_Report_${report.id.substring(0, 5)}.pdf")
    }

    private fun drawResult(canvas: Canvas, result: CBRCalculationResult, startY: Float){
        var yPos = startY
        val resultPaint = Paint(createTextPaint()).apply { textSize = 16f }
        val textPaint = createTextPaint()

        drawTextPair(canvas, "Final CBR Value", "${String.format(Locale.US, "%.1f", result.finalCbrValue)}%", 40f, 400f, yPos, resultPaint)
        yPos += 25f

        canvas.drawLine(40f, yPos, PAGE_WIDTH - 40f, yPos, textPaint)
        yPos += 15

        drawTextPair(canvas, "CBR @ 2.5mm", "${String.format(Locale.US, "%.1f", result.cbrAt2_5)}%", 40f, 250f, yPos, textPaint)
        drawTextPair(canvas, "Load @ 2.5mm", "${String.format(Locale.US, "%.3f", result.loadAt2_5)} kN", 300f, 450f, yPos, textPaint)
        yPos += 20f

        drawTextPair(canvas, "CBR @ 5.0mm", "${String.format(Locale.US, "%.1f", result.cbrAt5_0)}%", 40f, 250f, yPos, textPaint)
        drawTextPair(canvas, "Load @ 5.0mm", "${String.format(Locale.US, "%.3f", result.loadAt5_0)} kN", 300f, 450f, yPos, textPaint)
        yPos += 20f

        drawTextPair(canvas, "Curve Corrected", if(result.isCorrected) "Yes" else "No", 40f, 250f, yPos, textPaint)
    }
}
