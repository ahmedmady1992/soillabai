
package com.example.soillab.reports

import android.content.Context
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import com.example.soillab.R
import com.example.soillab.correction.OversizeCorrectionReport
import com.example.soillab.project.Project
import java.util.*

object OversizeCorrectionReportRenderer : ReportRenderer() {

    fun createPdf(
        context: Context,
        report: OversizeCorrectionReport,
        project: Project?
    ) {
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas

        val textPaint = createTextPaint()

        // 1. Header
        drawHeader(canvas, "Oversize Correction (ASTM D4718)")

        // 2. Project Info
        var yPos = 120f
        drawProjectInfo(canvas, project, yPos, context)
        yPos += 80

        // 3. Test Info
        drawSectionHeader(canvas, context.getString(R.string.project_identifiers), yPos)
        yPos += 20f
        drawTextPair(canvas, context.getString(R.string.borehole_name_label), report.testInfo.boreholeNo, 40f, 300f, yPos, textPaint)
        yPos += 20f
        drawTextPair(canvas, context.getString(R.string.sample_no), report.testInfo.sampleNo, 40f, 300f, yPos, textPaint)
        yPos += 20f
        drawTextPair(canvas, context.getString(R.string.test_date), report.testInfo.testDate, 40f, 300f, yPos, textPaint)

        // 4. Fine Fraction Data
        yPos += 40f
        drawSectionHeader(canvas, "Fine Fraction Data", yPos)
        yPos += 20f
        drawTextPair(canvas, "Percent Fine (Pf)", "${report.data.percentFine}%", 40f, 250f, yPos, textPaint)
        drawTextPair(canvas, "Water Content (wf)", "${report.data.fineWaterContent}%", 300f, 450f, yPos, textPaint)
        yPos += 20f
        drawTextPair(canvas, "Dry Density (γd,f)", report.data.fineDryDensity, 40f, 250f, yPos, textPaint)


        // 5. Coarse Fraction Data
        yPos += 40f
        drawSectionHeader(canvas, "Coarse Fraction Data", yPos)
        yPos += 20f
        drawTextPair(canvas, "Water Content (wc)", "${report.data.coarseWaterContent}%", 40f, 250f, yPos, textPaint)
        drawTextPair(canvas, "Specific Gravity (Gs,c)", report.data.coarseSpecGravity, 300f, 450f, yPos, textPaint)


        // 6. Final Result
        yPos += 40f
        report.result?.let {
             drawSectionHeader(canvas, context.getString(R.string.analysis_results), yPos)
            yPos += 20
            val resultPaint = Paint(createTextPaint()).apply { textSize = 16f }

            drawTextPair(canvas, "Corrected Dry Density (γd,T)", String.format(Locale.US, "%.3f", it.correctedDryDensity), 40f, 400f, yPos, resultPaint)
            yPos += 25f
            drawTextPair(canvas, "Corrected Water Content (wT)", "${String.format(Locale.US, "%.2f", it.correctedWaterContent)}%", 40f, 400f, yPos, resultPaint)
        }


        document.finishPage(page)
        saveAndOpenFile(context, document, "OversizeCorrection_Report_${report.id.substring(0, 5)}.pdf")
    }
}
