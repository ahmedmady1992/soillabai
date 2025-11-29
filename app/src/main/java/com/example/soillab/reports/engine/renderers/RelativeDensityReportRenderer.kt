package com.example.soillab.reports.engine.renderers

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import com.example.soillab.relativesandtest.RelativeDensityReport
import java.util.Locale

class RelativeDensityReportRenderer {

    private val paintLabel = Paint().apply { textSize = 10f; typeface = Typeface.DEFAULT_BOLD }
    private val paintValue = Paint().apply { textSize = 10f }
    private val paintSectionHeader = Paint().apply { textSize = 12f; typeface = Typeface.DEFAULT_BOLD; color = ReportColors.HEADING_COLOR }
    private val paintResultLabel = Paint().apply { textSize = 11f; typeface = Typeface.DEFAULT_BOLD }
    private val paintResultValue = Paint().apply { textSize = 11f; }
    private val paintPrimaryResult = Paint().apply { textSize = 14f; typeface = Typeface.DEFAULT_BOLD; }
    private val paintLine = Paint().apply { color = ReportColors.LINE_COLOR; strokeWidth = 1f }

    private val marginLeft = 40f
    private val contentWidth = 595 - (marginLeft * 2)

    fun render(canvas: Canvas, startY: Float, contentWidth: Float, report: RelativeDensityReport) {
        var currentY = startY

        // Section: Test Data
        currentY += 15f
        canvas.drawText("TEST DATA", marginLeft, currentY, paintSectionHeader)
        currentY += 5f
        canvas.drawLine(marginLeft, currentY, marginLeft + contentWidth, currentY, paintLine)
        currentY += 15f

        drawTwoColumnRow(canvas, currentY, "Wet Soil + Container (g):", report.data.wetSoilContainer, "Container Weight (g):", report.data.containerWeight)
        currentY += 20f
        drawTwoColumnRow(canvas, currentY, "Dry Soil Weight (g):", report.data.drySoilWeight, "Volume (cc):", report.data.volume)
        currentY += 20f
        drawTwoColumnRow(canvas, currentY, "Max Density (g/cc):", report.data.maxDensity, "Min Density (g/cc):", report.data.minDensity)
        currentY += 20f
        drawTwoColumnRow(canvas, currentY, "Required Rel. Density (%):", report.data.requiredCompaction, "", "")


        // Section: Results
        currentY += 35f
        canvas.drawText("RESULTS", marginLeft, currentY, paintSectionHeader)
        currentY += 5f
        canvas.drawLine(marginLeft, currentY, marginLeft + contentWidth, currentY, paintLine)
        currentY += 20f

        report.result?.let { result ->
            val col1X = marginLeft + 80f
            val col2X = marginLeft + contentWidth / 2 + 80f

            drawResultRow(canvas, currentY, "Moisture Content:", String.format(Locale.US, "%.1f %%", result.moistureContent), col1X, col2X)
            currentY += 25f
            drawResultRow(canvas, currentY, "Dry Density:", String.format(Locale.US, "%.3f g/cc", result.dryDensity), col1X, col2X)
            currentY += 25f
            
            currentY += 10f
            canvas.drawLine(marginLeft, currentY, marginLeft + contentWidth, currentY, paintLine)
            currentY += 25f

            val resultColor = if (result.isPass) ReportColors.PASS_COLOR else ReportColors.FAIL_COLOR
            paintPrimaryResult.color = resultColor
            canvas.drawText("Relative Density (Dr):", marginLeft + 120f, currentY, paintPrimaryResult)
            canvas.drawText(String.format(Locale.US, "%.1f %%", result.relativeDensity), marginLeft + 300f, currentY, paintPrimaryResult)

        } ?: run {
            canvas.drawText("No results calculated.", marginLeft + 20f, currentY, paintValue)
        }
    }

    private fun drawTwoColumnRow(canvas: Canvas, y: Float, label1: String, value1: String, label2: String, value2: String) {
        val col1LabelX = marginLeft + 20f
        val col1ValueX = col1LabelX + 130f
        val col2LabelX = marginLeft + contentWidth / 2
        val col2ValueX = col2LabelX + 130f

        canvas.drawText(label1, col1LabelX, y, paintLabel)
        canvas.drawText(value1, col1ValueX, y, paintValue)
        canvas.drawText(label2, col2LabelX, y, paintLabel)
        canvas.drawText(value2, col2ValueX, y, paintValue)
    }
    
    private fun drawResultRow(canvas: Canvas, y: Float, label: String, value: String, labelX: Float, valueX: Float) {
        canvas.drawText(label, labelX, y, paintResultLabel)
        canvas.drawText(value, valueX, y, paintResultValue)
    }
}
