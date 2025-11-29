package com.example.soillab.reports.engine.renderers

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import com.example.soillab.aggquality.SoundnessReport
import com.example.soillab.aggquality.SoundnessSolutionType
import java.util.Locale

class SoundnessReportRenderer {

    private val paintText = Paint().apply { color = Color.BLACK; textSize = 9f; isAntiAlias = true }
    private val paintTextBold = Paint(paintText).apply { isFakeBoldText = true }
    private val paintLine = Paint().apply { color = Color.DKGRAY; strokeWidth = 0.5f; style = Paint.Style.STROKE }
    private val paintTableHeader = Paint(paintTextBold).apply { color = Color.WHITE }
    private val paintHeaderBg = Paint().apply { color = Color.parseColor("#37474F"); style = Paint.Style.FILL }
    private val paintResult = Paint(paintTextBold).apply { textSize = 12f }

    fun render(canvas: Canvas, top: Float, contentWidth: Float, report: SoundnessReport) {
        var currentY = top + 10f
        val left = 40f
        val right = left + contentWidth

        // Test Parameters
        currentY = drawTestParameters(canvas, left, currentY, report)

        // Data Table
        currentY = drawDataTable(canvas, left, currentY, contentWidth, report)

        // Results
        report.result?.let {
            drawResults(canvas, left, right, currentY, it, report.data.specLimit)
        }
    }

    private fun drawTestParameters(canvas: Canvas, x: Float, y: Float, report: SoundnessReport): Float {
        val solution = if (report.data.solutionType == SoundnessSolutionType.SODIUM_SULFATE) "Sodium Sulfate" else "Magnesium Sulfate"
        canvas.drawText("Solution Used:", x, y, paintTextBold)
        canvas.drawText(solution, x + 150, y, paintText)
        return y + 25f
    }

    private fun drawDataTable(canvas: Canvas, x: Float, y: Float, width: Float, report: SoundnessReport): Float {
        val headers = listOf("Sieve Size", "Initial Weight (g)", "Final Weight (g)", "Percent Loss")
        val colWidths = floatArrayOf(0.3f, 0.25f, 0.25f, 0.2f)
        var currentY = y
        val rowHeight = 18f

        // Draw Headers
        val headerY = currentY + rowHeight
        canvas.drawRect(x, currentY, x + width, headerY, paintHeaderBg)
        var currentX = x
        headers.forEachIndexed { index, header ->
            canvas.drawText(header, currentX + 5, headerY - 5, paintTableHeader)
            currentX += width * colWidths[index]
        }
        currentY = headerY

        // Draw Data Rows
        report.data.fractions.forEachIndexed { index, fraction ->
            val loss = report.result?.individualLosses?.getOrNull(index) ?: 0.0
            val rowData = listOf(
                fraction.sieveSize,
                fraction.initialWeight,
                fraction.finalWeight,
                String.format(Locale.US, "%.1f", loss)
            )
            val rowBottom = currentY + rowHeight
            currentX = x
            rowData.forEachIndexed { colIndex, data ->
                canvas.drawText(data, currentX + 5, rowBottom - 5, paintText)
                currentX += width * colWidths[colIndex]
            }
            canvas.drawLine(x, rowBottom, x + width, rowBottom, paintLine)
            currentY = rowBottom
        }

        // Draw Table Borders
        currentX = x
        canvas.drawRect(x, y, x + width, currentY, paintLine)
        colWidths.forEach { w ->
            currentX += width * w
            canvas.drawLine(currentX, y, currentX, currentY, paintLine)
        }

        return currentY + 20f
    }

    private fun drawResults(canvas: Canvas, left: Float, right: Float, y: Float, result: com.example.soillab.aggquality.SoundnessTestResult, specLimitStr: String) {
        val specLimit = specLimitStr.toDoubleOrNull()
        val totalLoss = result.weightedAverageLoss

        canvas.drawText("Weighted Average Loss:", left, y, paintResult)
        canvas.drawText("${String.format(Locale.US, "%.1f", totalLoss)}%", right - 100, y, paintResult)

        specLimit?.let {
            val isPass = totalLoss <= it
            val passFailText = if (isPass) "PASS" else "FAIL"
            val resultPaint = Paint(paintResult).apply {
                color = if (isPass) Color.parseColor("#2E7D32") else Color.parseColor("#C62828")
            }
            canvas.drawText("$passFailText (Spec Limit: ${String.format(Locale.US, "%.1f", it)}%)", right - 100, y + 20f, resultPaint)
        }
    }
}
