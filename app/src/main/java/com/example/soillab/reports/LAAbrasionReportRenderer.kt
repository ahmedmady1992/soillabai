
package com.example.soillab.reports

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import com.example.soillab.R
import com.example.soillab.aggquality.LAAbrasionData
import com.example.soillab.aggquality.LAAbrasionResult
import com.example.soillab.aggquality.LaAbrasionTest
import com.example.soillab.project.Project
import java.util.*

object LAAbrasionReportRenderer : ReportRenderer() {

    fun createPdf(
        context: Context,
        report: LaAbrasionTest,
        project: Project?
    ) {
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas

        val textPaint = createTextPaint()
        val resultPaint = Paint(createHeaderPaint()).apply { textSize = 16f }

        // 1. Header
        drawHeader(canvas, context.getString(R.string.agg_la_abrasion_title))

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
        drawTextPair(canvas, context.getString(R.string.agg_la_grading_label), report.data.grading, 40f, 300f, yPos, textPaint)


        // 4. Data & Results
        yPos += 40f
        drawSectionHeader(canvas, context.getString(R.string.analysis_results), yPos)
        yPos += 25f
        canvas.drawLine(40f, yPos - 5, PAGE_WIDTH - 40f, yPos - 5, textPaint)
        yPos += 15

        drawTextPair(canvas, context.getString(R.string.agg_initial_weight_g), "${report.data.initialWeight} g", 40f, 400f, yPos, textPaint)
        yPos += 20f
        drawTextPair(canvas, context.getString(R.string.agg_final_weight_g), "${report.data.finalWeight} g", 40f, 400f, yPos, textPaint)
        yPos += 20f

        report.result?.let {
            drawTextPair(canvas, context.getString(R.string.agg_loss_weight_g), "${String.format(Locale.US, "%.1f", it.lossWeight)} g", 40f, 400f, yPos, textPaint)
        }

        yPos += 25f
        canvas.drawLine(40f, yPos - 5, PAGE_WIDTH - 40f, yPos - 5, textPaint)
        yPos += 20

        // Final Result
        report.result?.let {
            drawTextPair(canvas, context.getString(R.string.agg_la_abrasion_loss), "${String.format(Locale.US, "%.1f", it.percentLoss)}%", 40f, 400f, yPos, resultPaint)
            yPos += 20f
            val specText = context.getString(R.string.agg_la_spec_limit_percent) + " ${report.data.specLimit}%"
            val specLimit = report.data.specLimit.toDoubleOrNull() ?: 0.0
            val isPass = it.percentLoss <= specLimit
            val statusText = if(isPass) context.getString(R.string.pass) else context.getString(R.string.fail)
            canvas.drawText("($statusText)", 480f, yPos-20, textPaint.apply { color = if(isPass) Color.rgb(0, 150, 0) else Color.RED; isFakeBoldText = true })
            canvas.drawText(specText, 400f, yPos, textPaint)
        }

        document.finishPage(page)
        saveAndOpenFile(context, document, "LA_Abrasion_Report_${report.testId.substring(0, 5)}.pdf")
    }
}
