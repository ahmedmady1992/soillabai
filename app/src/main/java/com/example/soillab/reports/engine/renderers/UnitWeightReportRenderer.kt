package com.example.soillab.reports.engine.renderers

import android.graphics.*
import com.example.soillab.aggregate.UnitWeightTest
import com.example.soillab.reports.engine.Table
import java.util.*

class UnitWeightReportRenderer {
    fun render(canvas: Canvas, startY: Float, contentWidth: Float, report: UnitWeightTest) {
        val marginLeft = 40f
        var yPos = startY
        val tablePaint = createTextPaint()
        val tableHeaderPaint = createTextPaint().apply { typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD) }


        // --- TEST DATA SECTION ---
        drawSectionHeader(canvas, "Test Data (ASTM C29)", yPos, contentWidth)
        yPos += 30f

        val table = Table(
            startX = marginLeft,
            startY = yPos,
            width = contentWidth,
            numCols = 2,
            rowHeight = 28f
        )
        table.setHeader(canvas, tableHeaderPaint, "Description", "Value")
        
        table.addRow(canvas, tablePaint, "Nominal Max Size (NMAS)", report.nmas)
        table.addRow(canvas, tablePaint, "Compaction Method", report.method.name)
        table.addRow(canvas, tablePaint, "Bulk Dry Specific Gravity (Gs)", report.bulkSpecificGravity)
        
        table.draw(canvas, Paint().apply { color = Color.BLACK; strokeWidth = 1f; style = Paint.Style.STROKE })
        yPos = table.getCurrentY() + 40f

        // --- RESULTS SECTION ---
        report.result?.let { res ->
            drawSectionHeader(canvas, "Calculated Results", yPos, contentWidth)
            yPos += 30f

            val resultTable = Table(
                startX = marginLeft,
                startY = yPos,
                width = contentWidth,
                numCols = 3,
                rowHeight = 35f
            )
            resultTable.setColumnWidths(floatArrayOf(0.5f, 0.25f, 0.25f))
            resultTable.setHeader(canvas, tableHeaderPaint, "Parameter", "Value", "Unit")

            resultTable.addRow(
                canvas, tablePaint,
                "Unit Weight (Bulk Density)",
                String.format(Locale.US, "%.1f", res.unitWeight),
                "kg/m³"
            )
            res.voidsPercent?.let { voids ->
                resultTable.addRow(
                    canvas, tablePaint,
                    "Void Content",
                    String.format(Locale.US, "%.1f", voids),
                    "%"
                )
            }
            resultTable.draw(canvas, Paint().apply { color = Color.BLACK; strokeWidth = 1f; style = Paint.Style.STROKE })
        }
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
