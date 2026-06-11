
package com.example.soillab.reports

import android.content.Context
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import com.example.soillab.R
import com.example.soillab.aggregate.AggregateSgTest
import com.example.soillab.aggregate.AggregateSgTestType
import com.example.soillab.project.Project
import java.util.*

object AggregateSgReportRenderer : ReportRenderer() {

    fun createPdf(
        context: Context,
        report: AggregateSgTest,
        project: Project?
    ) {
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas

        val textPaint = createTextPaint()

        // 1. Header
        val testType = if (report.testType == AggregateSgTestType.COARSE) "Coarse Aggregate" else "Fine Aggregate"
        drawHeader(canvas, "Specific Gravity & Absorption of $testType")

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
        yPos += 20f
        val astm = if (report.testType == AggregateSgTestType.COARSE) "ASTM C127" else "ASTM C128"
        drawTextPair(canvas, "Test Method", astm, 40f, 300f, yPos, textPaint)


        // 4. Data
        yPos += 40f
        drawSectionHeader(canvas, "Measurements", yPos)
        yPos += 25f
        if (report.testType == AggregateSgTestType.COARSE) {
            drawTextPair(canvas, context.getString(R.string.agg_dry_mass_a), "${report.data.coarseDryMass} g", 40f, 400f, yPos, textPaint)
            yPos += 20f
            drawTextPair(canvas, context.getString(R.string.agg_ssd_mass_b), "${report.data.coarseSsdMass} g", 40f, 400f, yPos, textPaint)
            yPos += 20f
            drawTextPair(canvas, context.getString(R.string.agg_submerged_mass_c), "${report.data.coarseSubmergedMass} g", 40f, 400f, yPos, textPaint)
        } else {
             drawTextPair(canvas, context.getString(R.string.agg_dry_mass_a), "${report.data.fineDryMass} g", 40f, 400f, yPos, textPaint)
            yPos += 20f
            drawTextPair(canvas, context.getString(R.string.agg_pyc_water_b), "${report.data.pycnometerWaterMass} g", 40f, 400f, yPos, textPaint)
            yPos += 20f
            drawTextPair(canvas, context.getString(R.string.agg_pyc_sample_water_c), "${report.data.pycnometerSampleWaterMass} g", 40f, 400f, yPos, textPaint)
             yPos += 20f
            drawTextPair(canvas, context.getString(R.string.agg_ssd_mass_s), "${report.data.fineSsdMass} g", 40f, 400f, yPos, textPaint)
        }


        // 5. Results
        yPos += 40f
        drawSectionHeader(canvas, context.getString(R.string.analysis_results), yPos)
         yPos += 5
        canvas.drawLine(40f, yPos, PAGE_WIDTH - 40f, yPos, textPaint)
        yPos += 20

        val resultPaint = Paint(createTextPaint()).apply { textSize = 16f }
        report.result?.bulkDryGs?.let {
            drawTextPair(canvas, context.getString(R.string.agg_bulk_dry_sg), String.format(Locale.US, "%.3f", it), 40f, 400f, yPos, resultPaint)
            yPos += 25f
        }
        report.result?.bulkSsdGs?.let {
            drawTextPair(canvas, context.getString(R.string.agg_bulk_ssd_sg), String.format(Locale.US, "%.3f", it), 40f, 400f, yPos, textPaint)
            yPos += 20f
        }
        report.result?.apparentGs?.let {
            drawTextPair(canvas, context.getString(R.string.agg_apparent_sg), String.format(Locale.US, "%.3f", it), 40f, 400f, yPos, textPaint)
            yPos += 20f
        }
        report.result?.absorption?.let {
            yPos += 10f
            canvas.drawLine(40f, yPos, PAGE_WIDTH - 40f, yPos, textPaint)
            yPos += 20f
            drawTextPair(canvas, context.getString(R.string.agg_absorption), "${String.format(Locale.US, "%.2f", it)}%", 40f, 400f, yPos, resultPaint)
        }


        document.finishPage(page)
        saveAndOpenFile(context, document, "AggregateSG_Report_${report.testId.substring(0, 5)}.pdf")
    }
}
