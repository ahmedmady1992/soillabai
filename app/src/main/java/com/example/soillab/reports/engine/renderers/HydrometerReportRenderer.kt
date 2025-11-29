package com.example.soillab.reports.engine.renderers

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import com.example.soillab.hydrometer.HydrometerResult
import java.text.DecimalFormat

class HydrometerReportRenderer {

    private val paintTableHeader = Paint().apply {
        color = Color.BLACK
        textSize = 9f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
        isAntiAlias = true
    }

    private val paintTableCell = Paint().apply {
        color = Color.BLACK
        textSize = 9f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        textAlign = Paint.Align.CENTER
        isAntiAlias = true
    }

    private val paintLine = Paint().apply {
        color = Color.DKGRAY
        strokeWidth = 0.5f
        style = Paint.Style.STROKE
    }

    private val paintSectionTitle = Paint().apply {
        color = Color.BLACK
        textSize = 12f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        textAlign = Paint.Align.LEFT
        isAntiAlias = true
    }

    fun render(canvas: Canvas, startY: Float, width: Float, resultData: HydrometerResult) {
        var currentY = startY

        // --- Section Title ---
        canvas.drawText("Hydrometer Analysis Results", 40f, currentY, paintSectionTitle)
        currentY += 25

        // --- Table ---
        val tableTopY = currentY
        val rowHeight = 20f
        val numColumns = 4
        val colWidth = width / numColumns
        val tableHeaderY = tableTopY + 15

        // Draw Header
        val headers = listOf("Elapsed Time\n(min)", "Corrected\nReading (R)", "Particle Diameter\n(mm)", "% Finer")
        headers.forEachIndexed { index, header ->
            val x = 40f + (index * colWidth) + (colWidth / 2)
            // Manual text wrapping for header
            val lines = header.split("\n")
            var textY = tableHeaderY - ((lines.size -1) * paintTableHeader.textSize / 2)
            for(line in lines) {
                canvas.drawText(line, x, textY, paintTableHeader)
                textY += paintTableHeader.textSize + 2
            }
        }
        currentY = tableTopY + rowHeight + 10 // Move below header text
        canvas.drawLine(40f, currentY, 40f + width, currentY, paintLine) // Line under header
        currentY += 5


        // Draw Rows
        val dfTime = DecimalFormat("#0.0")
        val dfRc = DecimalFormat("#0.0")
        val dfD = DecimalFormat("#0.0000")
        val dfP = DecimalFormat("#0.0")

        resultData.hydrometerResultPoints.forEach { point ->
            val rowY = currentY + 15
            canvas.drawText(dfTime.format(point.reading.elapsedTime.toDoubleOrNull() ?: 0.0), 40f + (0 * colWidth) + (colWidth / 2), rowY, paintTableCell)
            canvas.drawText(dfRc.format(point.correctedReading), 40f + (1 * colWidth) + (colWidth / 2), rowY, paintTableCell)
            canvas.drawText(dfD.format(point.particleDiameter), 40f + (2 * colWidth) + (colWidth / 2), rowY, paintTableCell)
            canvas.drawText(dfP.format(point.percentFiner), 40f + (3 * colWidth) + (colWidth / 2), rowY, paintTableCell)
            currentY += rowHeight
            canvas.drawLine(40f, currentY, 40f + width, currentY, paintLine)
        }
    }
}