package com.example.soillab.reports

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.soillab.R
import com.example.soillab.aggregate.AggregateSgReport
import com.example.soillab.aggregate.AggregateSgTestType
import com.example.soillab.project.Project
import java.util.*

object AggregateSgReportRenderer : ReportRenderer() {

    fun createPdf(
        context: Context,
        report: AggregateSgReport,
        project: Project?
    ) {
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas

        val textPaint = createTextPaint()
        val boldPaint = createTextPaint().apply { typeface = Typeface.DEFAULT_BOLD }

        // 1. Header
        val testTypeStr = if (report.testType == AggregateSgTestType.COARSE) "Coarse Aggregate" else "Fine Aggregate"
        drawHeader(canvas, "Specific Gravity & Absorption of $testTypeStr")

        // 2. Project Info
        var yPos = 120f
        drawProjectInfo(canvas, project, yPos, context)
        yPos += 80

        // 3. Test Details Table
        val details = listOf(
            context.getString(R.string.borehole_name_label) to report.testInfo.boreholeNo,
            context.getString(R.string.sample_no) to report.testInfo.sampleNo,
            context.getString(R.string.test_date) to report.testInfo.testDate,
            "Test Method" to (if (report.testType == AggregateSgTestType.COARSE) "ASTM C127" else "ASTM C128"),
            "NMAS" to report.data.nmas,
            "Temperature" to "${report.data.testTemperature} °C"
        )

        details.forEach { (label, value) ->
            drawTextPair(canvas, label, value, 40f, 300f, yPos, textPaint)
            yPos += 18f
        }

        // 4. Strict Tabular Data Section
        yPos += 40f
        drawSectionHeader(canvas, "Tabular Data & Analysis", yPos)
        yPos += 25f

        val isCoarse = report.testType == AggregateSgTestType.COARSE
        val labels = if (isCoarse) {
            listOf(
                "A. Mass of oven-dry sample in air, g",
                "B. Mass of S.S.D sample in air, g",
                "C. Mass of saturated sample in water, g",
                "D. Bulk Specific Gravity Gsb",
                "E. Bulk Specific Gravity s.s.d",
                "F. Apparent Specific Gravity Gsa",
                "G. Percent of Absorption"
            )
        } else {
            listOf(
                "A. Mass of oven-dry sample in air, g",
                "S. Mass of S.S.D sample in air, g",
                "B. Mass of pycnometer filled with water, g",
                "C. Mass of pycnom. with sample and water, g",
                "Gsb. Bulk Specific Gravity Gsb",
                "Gsb SSD. Bulk Specific Gravity S.S.D",
                "Gsa. Apparent Specific Gravity Gsa",
                "Abs. Percent of Absorption"
            )
        }
        val formulas = if (isCoarse) {
            listOf("", "", "", "A / (B - C)", "B / (B - C)", "A / (A - C)", "((B - A) / A) * 100")
        } else {
            listOf("", "", "", "", "A / (B + S - C)", "S / (B + S - C)", "A / (B + A - C)", "((S - A) / A) * 100")
        }

        val numTrials = report.data.trials.size
        val colWidths = mutableListOf(220f, 80f)
        val trialWidth = (PAGE_WIDTH - 80f - 220f - 80f - 80f) / numTrials
        for (i in 0 until numTrials) colWidths.add(trialWidth)
        colWidths.add(80f)

        // Draw Table Header
        var xPos = 40f
        canvas.drawRect(xPos, yPos, PAGE_WIDTH - 40f, yPos + 25f, Paint().apply { color = Color.LTGRAY; style = Paint.Style.FILL })
        canvas.drawText("Description", xPos + 5f, yPos + 17f, boldPaint)
        xPos += colWidths[0]
        canvas.drawText("Formula", xPos + 5f, yPos + 17f, boldPaint)
        xPos += colWidths[1]
        for (i in 1..numTrials) {
            canvas.drawText("Trial $i", xPos + 5f, yPos + 17f, boldPaint)
            xPos += colWidths[i + 1]
        }
        canvas.drawText("Average", xPos + 5f, yPos + 17f, boldPaint)
        yPos += 25f

        // Draw Table Rows
        for (i in labels.indices) {
            xPos = 40f
            canvas.drawText(labels[i], xPos + 5f, yPos + 17f, textPaint)
            xPos += colWidths[0]
            canvas.drawText(formulas[i], xPos + 5f, yPos + 17f, textPaint)
            xPos += colWidths[1]
            for (j in 0 until numTrials) {
                val trial = report.data.trials[j]
                val calc = if (j < report.result.trialResults.size) report.result.trialResults[j] else null
                val value = if (isCoarse) {
                    when (i) {
                        0 -> trial.dryMass
                        1 -> trial.ssdMass
                        2 -> trial.submergedMass
                        3 -> String.format(Locale.US, "%.3f", calc?.bulkDryGs ?: 0.0)
                        4 -> String.format(Locale.US, "%.3f", calc?.bulkSsdGs ?: 0.0)
                        5 -> String.format(Locale.US, "%.3f", calc?.apparentGs ?: 0.0)
                        6 -> String.format(Locale.US, "%.2f", calc?.absorption ?: 0.0)
                        else -> ""
                    }
                } else {
                    when (i) {
                        0 -> trial.dryMass
                        1 -> trial.ssdMass
                        2 -> trial.pycWaterMass
                        3 -> trial.pycSampleWaterMass
                        4 -> String.format(Locale.US, "%.3f", calc?.bulkDryGs ?: 0.0)
                        5 -> String.format(Locale.US, "%.3f", calc?.bulkSsdGs ?: 0.0)
                        6 -> String.format(Locale.US, "%.3f", calc?.apparentGs ?: 0.0)
                        7 -> String.format(Locale.US, "%.2f", calc?.absorption ?: 0.0)
                        else -> ""
                    }
                }
                canvas.drawText(value, xPos + 5f, yPos + 17f, textPaint)
                xPos += colWidths[j + 2]
            }
            
            val resultStartIdx = if (isCoarse) 3 else 4
            val avgValue = if (i >= resultStartIdx) {
                when (i - resultStartIdx) {
                    0 -> String.format(Locale.US, "%.3f", report.result.avgBulkDryGs)
                    1 -> String.format(Locale.US, "%.3f", report.result.avgBulkSsdGs)
                    2 -> String.format(Locale.US, "%.3f", report.result.avgApparentGs)
                    3 -> String.format(Locale.US, "%.2f", report.result.avgAbsorption)
                    else -> ""
                }
            } else ""
            canvas.drawText(avgValue, xPos + 5f, yPos + 17f, boldPaint)
            
            yPos += 22f
            canvas.drawLine(40f, yPos, PAGE_WIDTH - 40f, yPos, Paint().apply { color = Color.BLACK; strokeWidth = 0.5f })
        }

        document.finishPage(page)
        saveAndOpenFile(context, document, "AggregateSG_Report_${System.currentTimeMillis()}.pdf")
    }
}
