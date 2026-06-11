package com.example.soillab.reports.engine.renderers

import android.graphics.*
import com.example.soillab.aggquality.ClayLumpsReport
import com.example.soillab.reports.engine.Table
import java.util.*

class ClayLumpsReportRenderer {

    fun render(canvas: Canvas, startY: Float, contentWidth: Float, report: ClayLumpsReport) {
        val marginLeft = 40f
        var yPos = startY
        val tablePaint = createTextPaint()
        val headerPaint = createTextPaint().apply { typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD) }

        // --- SECTION HEADER ---
        drawSectionHeader(canvas, "Test Data & Weighted Analysis (ASTM C142)", yPos, contentWidth)
        yPos += 30f

        // --- TABLE CONFIGURATION ---
        val numCols = 8
        val proportions = floatArrayOf(0.12f, 0.12f, 0.10f, 0.12f, 0.12f, 0.12f, 0.15f, 0.15f)
        val table = Table(marginLeft, yPos, contentWidth, numCols, 24f)
        table.setColumnWidths(proportions)

        // Header Row
        table.setHeader(canvas, headerPaint, 
            "Pass S.", "Ret. S.", "Grad %", "Initial g", "Test S.", "Ret. g", "% Clay", "Weighted %"
        )

        // Data Rows
        report.data.fractions.forEachIndexed { index, fraction ->
            val calc = if (index < report.result.fractionCalculations.size) report.result.fractionCalculations[index] else null
            table.addRow(canvas, tablePaint,
                fraction.passingSieve,
                fraction.retainedSieve,
                fraction.originalGradingPercent,
                fraction.initialMass,
                fraction.testSieve,
                fraction.retainedMassAfter,
                String.format(Locale.US, "%.2f", calc?.percentLoss ?: 0.0),
                String.format(Locale.US, "%.2f", calc?.weightedLoss ?: 0.0)
            )
        }

        // Footer Total Row
        val totalGrading = report.data.fractions.sumOf { it.originalGradingPercent.toDoubleOrNull() ?: 0.0 }
        val totalInitialMass = report.data.fractions.sumOf { it.initialMass.toDoubleOrNull() ?: 0.0 }
        
        table.addRow(canvas, headerPaint,
            "TOTAL",
            "",
            String.format(Locale.US, "%.1f", totalGrading),
            String.format(Locale.US, "%.1f", totalInitialMass),
            "",
            "",
            "",
            String.format(Locale.US, "%.2f %%", report.result.totalWeightedLossPercent)
        )

        table.draw(canvas, Paint().apply { color = Color.BLACK; strokeWidth = 1f; style = Paint.Style.STROKE })
        
        // --- SUMMARY BOX ---
        yPos = table.getCurrentY() + 40f
        val resultPaint = Paint(headerPaint).apply { textSize = 14f }
        val passFail = if (report.result.isPassing) "PASS" else "FAIL"
        val statusColor = if (report.result.isPassing) Color.parseColor("#006400") else Color.RED
        resultPaint.color = statusColor
        
        canvas.drawText("FINAL RESULT: ${String.format(Locale.US, "%.2f%%", report.result.totalWeightedLossPercent)} ($passFail)", marginLeft, yPos, resultPaint)
    }

    private fun createTextPaint(): Paint {
        return Paint().apply {
            color = Color.BLACK
            textSize = 9f
            isAntiAlias = true
        }
    }

    private fun drawSectionHeader(canvas: Canvas, title: String, y: Float, contentWidth: Float) {
        val marginLeft = 40f
        val paint = createTextPaint().apply {
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textSize = 10f
        }
        canvas.drawText(title.uppercase(Locale.ROOT), marginLeft, y, paint)
        canvas.drawLine(marginLeft, y + 5f, marginLeft + contentWidth, y + 5f, paint)
    }
}
