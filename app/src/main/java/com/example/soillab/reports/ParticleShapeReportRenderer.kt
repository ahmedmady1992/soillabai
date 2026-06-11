
package com.example.soillab.reports

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import com.example.soillab.R
import com.example.soillab.aggquality.ParticleShapeReport
import com.example.soillab.aggquality.ParticleShapeType
import com.example.soillab.project.Project
import java.util.*

object ParticleShapeReportRenderer : ReportRenderer() {

    fun createPdf(
        context: Context,
        report: ParticleShapeReport,
        project: Project?
    ) {
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas

        val textPaint = createTextPaint()
        val resultPaint = Paint(createHeaderPaint()).apply { textSize = 16f }
        val particleType = if (report.data.particleType == ParticleShapeType.FLAKY) "Flaky" else "Elongated"


        // 1. Header
        drawHeader(canvas, context.getString(R.string.particle_shape_title))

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
        drawTextPair(canvas, "Particle Type", "$particleType (Ratio ${report.data.ratio})", 40f, 300f, yPos, textPaint)


        // 4. Data & Results
        yPos += 40f
        drawSectionHeader(canvas, context.getString(R.string.analysis_results), yPos)
        yPos += 25f
        canvas.drawLine(40f, yPos - 5, PAGE_WIDTH - 40f, yPos - 5, textPaint)
        yPos += 15

        drawTextPair(canvas, "Total Weight of Test Fraction", "${report.data.initialWeight} g", 40f, 400f, yPos, textPaint)
        yPos += 20f
        drawTextPair(canvas, "Weight Exceeding Ratio", "${report.data.weightExceedingRatio} g", 40f, 400f, yPos, textPaint)
        yPos += 25f
        canvas.drawLine(40f, yPos - 5, PAGE_WIDTH - 40f, yPos - 5, textPaint)
        yPos += 20


        // Final Result
        report.result?.let {
            val resultTitle = "Percent $particleType"
            drawTextPair(canvas, resultTitle, "${String.format(Locale.US, "%.1f", it.percentExceedingRatio)}%", 40f, 400f, yPos, resultPaint)
            yPos += 20f
            val specText = "Specification Limit: ${report.data.specLimit}%"
            val specLimit = report.data.specLimit.toDoubleOrNull() ?: 0.0
            val isPass = it.percentExceedingRatio <= specLimit
            val statusText = if(isPass) context.getString(R.string.pass) else context.getString(R.string.fail)
            canvas.drawText("($statusText)", 480f, yPos-20, textPaint.apply { color = if(isPass) Color.rgb(0, 150, 0) else Color.RED; isFakeBoldText = true })
            canvas.drawText(specText, 400f, yPos, textPaint)
        }

        document.finishPage(page)
        saveAndOpenFile(context, document, "ParticleShape_Report_${report.id.substring(0, 5)}.pdf")
    }
}
