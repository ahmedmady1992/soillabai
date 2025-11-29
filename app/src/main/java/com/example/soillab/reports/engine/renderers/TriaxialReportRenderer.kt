package com.example.soillab.reports.engine.renderers

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import com.example.soillab.triaxial.TriaxialTestReport
import java.util.Locale

class TriaxialReportRenderer {

    private val sectionTitlePaint = Paint().apply {
        textSize = 12f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        isAntiAlias = true
    }

    private val labelPaint = Paint().apply {
        textSize = 10f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        isAntiAlias = true
    }

    private val valuePaint = Paint().apply {
        textSize = 10f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        textAlign = Paint.Align.RIGHT
        isAntiAlias = true
    }

    private val resultPaint = Paint().apply {
        textSize = 14f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        isAntiAlias = true
    }

    private val paintLine = Paint().apply {
        color = Color.BLACK
        strokeWidth = 0.8f
        style = Paint.Style.STROKE
        isAntiAlias = true
    }

    private val paintHeaderBg = Paint().apply {
        color = Color.parseColor("#E0E0E0")
        style = Paint.Style.FILL
    }

    private val paintTableFillOdd = Paint().apply {
        color = Color.parseColor("#F9F9F9")
        style = Paint.Style.FILL
    }

    fun render(canvas: Canvas, yPos: Float, contentWidth: Float, report: TriaxialTestReport) {
        var currentY = yPos
        val marginLeft = 40f

        // --- SPECIMEN GEOMETRY ---
        canvas.drawText("SAMPLE GEOMETRY", marginLeft, currentY, sectionTitlePaint)
        currentY += 25f

        val col1LabelX = marginLeft + 10f
        val col1ValueX = marginLeft + (contentWidth * 0.45f)
        val col2LabelX = marginLeft + (contentWidth * 0.55f)
        val col2ValueX = marginLeft + contentWidth - 10f
        val rowHeight = 22f

        drawRow(canvas, "Diameter (mm)", report.data.sampleDiameter, col1LabelX, col1ValueX, currentY)
        drawRow(canvas, "Height (mm)", report.data.sampleHeight, col2LabelX, col2ValueX, currentY)
        currentY += 35f

        // --- SPECIMEN DATA TABLE ---
        currentY = drawSpecimensTable(canvas, marginLeft, currentY, contentWidth, report)
        currentY += 35f

        // --- RESULTS ---
        canvas.drawText("SHEAR STRENGTH PARAMETERS (ASTM D2850/D4767)", marginLeft, currentY, sectionTitlePaint)
        currentY += 25f

        report.result?.let { result ->
            val resultValueX = marginLeft + contentWidth - 20f
            
            drawResultRow(canvas, "Cohesion (c)", "${String.format(Locale.US, "%.2f", result.cohesion)} kPa", col1LabelX, resultValueX, currentY)
            currentY += rowHeight
            
            drawResultRow(canvas, "Friction Angle (φ)", "${String.format(Locale.US, "%.2f", result.frictionAngle)}°", col1LabelX, resultValueX, currentY)
            currentY += rowHeight + 10f
            
            canvas.drawLine(marginLeft, currentY - 5f, marginLeft + contentWidth, currentY - 5f, paintLine)
            
            // Note: Chart placeholder or more results can go here
        } ?: run {
            canvas.drawText("No results calculated.", marginLeft + 20f, currentY, labelPaint)
        }
    }

    private fun drawSpecimensTable(canvas: Canvas, x: Float, y: Float, width: Float, report: TriaxialTestReport): Float {
        val headers = listOf("Specimen No.", "Confining Stress (kPa)", "Deviator Stress (kPa)")
        val colWidths = floatArrayOf(0.3f, 0.35f, 0.35f)
        var currentY = y
        val rowHeight = 22f

        // Header
        val headerRect = RectF(x, currentY, x + width, currentY + rowHeight)
        canvas.drawRect(headerRect, paintHeaderBg)
        canvas.drawRect(headerRect, paintLine)
        
        var currentX = x
        headers.forEachIndexed { index, header ->
            val cellWidth = width * colWidths[index]
            canvas.drawText(header, currentX + cellWidth/2, currentY + 15f, labelPaint.apply { textAlign = Paint.Align.CENTER })
            if (index > 0) canvas.drawLine(currentX, currentY, currentX, currentY + rowHeight, paintLine)
            currentX += cellWidth
        }
        labelPaint.textAlign = Paint.Align.LEFT
        currentY += rowHeight

        // Rows
        report.data.specimens.forEachIndexed { i, s ->
            val rowRect = RectF(x, currentY, x + width, currentY + rowHeight)
            if (i % 2 == 1) canvas.drawRect(rowRect, paintTableFillOdd)
            canvas.drawRect(rowRect, paintLine)
            
            currentX = x
            val rowData = listOf(
                "Spec. ${s.id}",
                s.confiningStress,
                s.deviatorStress
            )
            rowData.forEachIndexed { colIndex, data ->
                val cellWidth = width * colWidths[colIndex]
                canvas.drawText(data, currentX + cellWidth/2, currentY + 15f, labelPaint.apply { textAlign = Paint.Align.CENTER })
                if (colIndex > 0) canvas.drawLine(currentX, currentY, currentX, currentY + rowHeight, paintLine)
                currentX += cellWidth
            }
            labelPaint.textAlign = Paint.Align.LEFT
            currentY += rowHeight
        }

        return currentY
    }

    private fun drawRow(canvas: Canvas, label: String, value: String, labelX: Float, valueX: Float, y: Float) {
        canvas.drawText(label, labelX, y, labelPaint)
        canvas.drawText(value, valueX, y, valuePaint)
    }

    private fun drawResultRow(canvas: Canvas, label: String, value: String, labelX: Float, valueX: Float, y: Float) {
        canvas.drawText(label, labelX, y, labelPaint)
        canvas.drawText(value, valueX, y, valuePaint)
    }
}
