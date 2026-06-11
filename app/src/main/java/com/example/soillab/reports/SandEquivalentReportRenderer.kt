package com.example.soillab.reports

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import com.example.soillab.R
import com.example.soillab.aggquality.SandEquivalentTestWithDetails
import com.example.soillab.project.Project
import java.util.*

object SandEquivalentReportRenderer : ReportRenderer() {

    fun createPdf(
        context: Context,
        report: SandEquivalentTestWithDetails,
        project: Project?
    ) {
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas

        val textPaint = createTextPaint()
        val headerPaint = createHeaderPaint()
        val resultPaint = Paint(headerPaint).apply { textSize = 16f }

        // 1. Header
        drawHeader(canvas, context.getString(R.string.sand_equivalent_title))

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

        // 4. Readings
        yPos += 40f
        drawSectionHeader(canvas, context.getString(R.string.sand_eq_readings_title), yPos)
        yPos += 25f

        // Table Header
        canvas.drawText(context.getString(R.string.sand_eq_clay_reading), 150f, yPos, headerPaint)
        canvas.drawText(context.getString(R.string.sand_eq_sand_reading), 300f, yPos, headerPaint)
        canvas.drawText("SE Value", 450f, yPos, headerPaint)
        yPos += 5
        canvas.drawLine(40f, yPos, PAGE_WIDTH - 40f, yPos, textPaint)
        yPos += 15

        report.readings.forEachIndexed { index, reading ->
            canvas.drawText("Reading ${index + 1}", 40f, yPos, textPaint)
            canvas.drawText(reading.clayReading, 150f, yPos, textPaint)
            canvas.drawText(reading.sandReading, 300f, yPos, textPaint)
            
            // Calculate individual SE value on the fly
            val sand = reading.sandReading.toDoubleOrNull()
            val clay = reading.clayReading.toDoubleOrNull()
            if (sand != null && clay != null && clay != 0.0) {
                val seValue = (sand / clay) * 100
                canvas.drawText(String.format(Locale.US, "%.0f", seValue), 450f, yPos, textPaint)
            }
            yPos += 20f
        }

        // 5. Results
        yPos += 25f
        drawSectionHeader(canvas, context.getString(R.string.analysis_results), yPos)
        yPos += 5
        canvas.drawLine(40f, yPos, PAGE_WIDTH - 40f, yPos, textPaint)
        yPos += 20

        report.test.result?.let {
            drawTextPair(canvas, context.getString(R.string.sand_eq_average_result), "${String.format(Locale.US, "%.0f", it.averageResult)}%", 40f, 400f, yPos, resultPaint)
            yPos += 20f

            val specLimitStr = report.test.specLimit
            val specText = context.getString(R.string.sand_eq_spec_limit) + ": $specLimitStr%"
            val specLimit = specLimitStr.toDoubleOrNull() ?: 0.0
            val isPass = it.averageResult >= specLimit
            val statusText = if(isPass) context.getString(R.string.pass) else context.getString(R.string.fail)
            canvas.drawText("($statusText)", 480f, yPos-20, textPaint.apply { color = if(isPass) Color.rgb(0, 150, 0) else Color.RED; isFakeBoldText = true })
            canvas.drawText(specText, 400f, yPos, textPaint)
        }

        document.finishPage(page)
        saveAndOpenFile(context, document, "SandEquivalent_Report_${report.test.testId.take(5)}.pdf")
    }
}
