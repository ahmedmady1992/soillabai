
package com.example.soillab.reports

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.soillab.R
import com.example.soillab.cbr.CbrResult
import com.example.soillab.cbr.CbrTestWithDetails
import com.example.soillab.project.Project
import java.util.*

object CBRReportRenderer : ReportRenderer() {

    fun createPdf(
        context: Context,
        report: CbrTestWithDetails,
        project: Project?,
        chartBitmap: Bitmap?
    ) {
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas

        val textPaint = createTextPaint()
        val labelX = 45f
        val valueX = 180f
        val col2LabelX = 310f
        val col2ValueX = 450f

        // 1. Header
        drawHeader(canvas, "California Bearing Ratio (CBR) Test")

        // 2. Project Info
        var yPos = 120f
        drawProjectInfo(canvas, project, yPos, context)
        yPos += 80

        // 3. Test Identifiers
        drawSectionHeader(canvas, "Sample Identifiers", yPos)
        yPos += 25f
        drawTextPair(canvas, "Borehole No", report.test.testInfo.boreholeNo, labelX, valueX, yPos, textPaint)
        drawTextPair(canvas, "Sample No", report.test.testInfo.sampleNo, col2LabelX, col2ValueX, yPos, textPaint)
        yPos += 20f
        drawTextPair(canvas, "Test Date", report.test.testInfo.testDate, labelX, valueX, yPos, textPaint)
        drawTextPair(canvas, "Test Purpose", report.test.testPurpose.name, col2LabelX, col2ValueX, yPos, textPaint)


        // 4. Test Parameters
        yPos += 40f
        drawSectionHeader(canvas, "Test Parameters", yPos)
        yPos += 25f
        drawTextPair(canvas, "Dry Density", "${report.test.dryDensity} g/cm³", labelX, valueX, yPos, textPaint)
        drawTextPair(canvas, "Moisture Content", "${report.test.moistureContent}%", col2LabelX, col2ValueX, yPos, textPaint)
        yPos += 20f
        drawTextPair(canvas, "Surcharge", "${report.test.surchargeWeight} kg", labelX, valueX, yPos, textPaint)
        drawTextPair(canvas, "Soaking Time", "${report.test.soakingTime} days", col2LabelX, col2ValueX, yPos, textPaint)

        // 5. Chart (if available)
        yPos += 40f
        chartBitmap?.let {
            val aspectRatio = it.width.toFloat() / it.height.toFloat()
            val chartWidth = PAGE_WIDTH - 100
            val chartHeight = (chartWidth / aspectRatio).toInt()
            val destRect = Rect(50, yPos.toInt(), 50 + chartWidth, yPos.toInt() + chartHeight)
            canvas.drawBitmap(it, null, destRect, null)
            yPos += chartHeight + 30
        }


        // 6. Results
        report.result?.let {
            if (yPos > PAGE_HEIGHT - 150) {
                 document.finishPage(page)
                 val page2 = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 2).create())
                 drawResult(page2.canvas, it, 100f)
                 document.finishPage(page2)
            } else {
                 drawResult(canvas, it, yPos)
                 document.finishPage(page)
            }
        } ?: run {
            document.finishPage(page)
        }


        saveAndOpenFile(context, document, "CBR_Report_${report.test.testInfo.sampleNo.replace(" ", "_")}.pdf")
    }

    private fun drawResult(canvas: Canvas, result: CbrResult, startY: Float){
        var yPos = startY
        drawSectionHeader(canvas, "Calculated Results", yPos)
        yPos += 30f
        
        val resultPaint = Paint(createTextPaint()).apply { textSize = 14f }
        val textPaint = createTextPaint()

        drawTextPair(canvas, "Final CBR Value", "${String.format(Locale.US, "%.1f", result.finalCbrValue)}%", 45f, 200f, yPos, resultPaint.apply { typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD) })
        yPos += 30f

        drawTextPair(canvas, "CBR @ 2.5mm", "${String.format(Locale.US, "%.1f", result.cbrAt2_5)}%", 45f, 180f, yPos, textPaint)
        drawTextPair(canvas, "Load @ 2.5mm", "${String.format(Locale.US, "%.3f", result.loadAt2_5)} kN", 310f, 450f, yPos, textPaint)
        yPos += 20f

        drawTextPair(canvas, "CBR @ 5.0mm", "${String.format(Locale.US, "%.1f", result.cbrAt5_0)}%", 45f, 180f, yPos, textPaint)
        drawTextPair(canvas, "Load @ 5.0mm", "${String.format(Locale.US, "%.3f", result.loadAt5_0)} kN", 310f, 450f, yPos, textPaint)
        yPos += 25f

        drawTextPair(canvas, "Curve Correction Applied", if(result.isCorrectionApplied) "Yes" else "No", 45f, 230f, yPos, textPaint)
    }
}
