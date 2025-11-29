
package com.example.soillab.reports

import android.content.Context
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import com.example.soillab.R
import com.example.soillab.aggregate.UnitWeightReport
import com.example.soillab.project.Project
import java.util.*

object UnitWeightReportRenderer : ReportRenderer() {

    fun createPdf(
        context: Context,
        report: UnitWeightReport,
        project: Project?
    ) {
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas

        val textPaint = createTextPaint()

        // 1. Header
        drawHeader(canvas, "Unit Weight of Aggregate")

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

        // 4. Data
        yPos += 40f
        drawSectionHeader(canvas, "Measurements", yPos)
        yPos += 25f
        drawTextPair(canvas, "Mass of Measure", "${report.data.measureMass} kg", 40f, 400f, yPos, textPaint)
        yPos += 20f
        drawTextPair(canvas, "Mass of Measure + Aggregate", "${report.data.measurePlusAggMass} kg", 40f, 400f, yPos, textPaint)
        yPos += 20f
        drawTextPair(canvas, "Volume of Measure", "${report.data.measureVolume} m³", 40f, 400f, yPos, textPaint)
        yPos += 20f
        drawTextPair(canvas, "Bulk Dry Specific Gravity", report.data.bulkDrySpecificGravity, 40f, 400f, yPos, textPaint)


        // 5. Results
        yPos += 40f
        drawSectionHeader(canvas, context.getString(R.string.analysis_results), yPos)
        yPos += 5
        canvas.drawLine(40f, yPos, PAGE_WIDTH - 40f, yPos, textPaint)
        yPos += 20

        val resultPaint = Paint(createTextPaint()).apply { textSize = 16f }
        report.result?.let {
            drawTextPair(canvas, "Unit Weight", "${String.format(Locale.US, "%.1f", it.unitWeight)} kg/m³", 40f, 400f, yPos, resultPaint)
            yPos += 25f

            it.voidsPercent?.let { voids ->
                drawTextPair(canvas, "Voids in Aggregate", "${String.format(Locale.US, "%.1f", voids)}%", 40f, 400f, yPos, resultPaint)
            }
        }

        document.finishPage(page)
        saveAndOpenFile(context, document, "UnitWeight_Report_${report.id.substring(0, 5)}.pdf")
    }
}
