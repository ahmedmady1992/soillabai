package com.example.soillab.reports.engine.renderers

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import com.example.soillab.directshear.DirectShearReport
import java.util.Locale

class DirectShearReportRenderer {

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

    fun render(canvas: Canvas, yPos: Float, contentWidth: Float, report: DirectShearReport) {
        var currentY = yPos
        val marginLeft = 40f

        // --- SPECIMEN DATA ---
        canvas.drawText("SPECIMEN GEOMETRY & DATA", marginLeft, currentY, sectionTitlePaint)
        currentY += 25f

        val col1LabelX = marginLeft + 10f
        val col1ValueX = marginLeft + (contentWidth * 0.45f)
        val col2LabelX = marginLeft + (contentWidth * 0.55f)
        val col2ValueX = marginLeft + contentWidth - 10f
        val rowHeight = 22f

        drawRow(canvas, "Sample Type", report.data.sampleType, col1LabelX, col1ValueX, currentY)
        drawRow(canvas, "Diameter (mm)", report.data.sampleDiameter, col2LabelX, col2ValueX, currentY)
        currentY += rowHeight

        drawRow(canvas, "Height (mm)", report.data.sampleHeight, col1LabelX, col1ValueX, currentY)
        currentY += 30f

        // --- SPECIMENS TABLE ---
        currentY = drawSpecimensTable(canvas, marginLeft, currentY, contentWidth, report)
        currentY += 30f

        // --- RESULTS ---
        canvas.drawText("STRENGTH PARAMETERS (ASTM D3080)", marginLeft, currentY, sectionTitlePaint)
        currentY += 25f

        report.result?.let { result ->
            val resultValueX = marginLeft + contentWidth - 20f
            
            canvas.drawText("PEAK STRENGTH", col1LabelX, currentY, sectionTitlePaint.apply { textSize = 10f })
            currentY += 20f
            
            drawResultRow(canvas, "Cohesion (c)", "${String.format(Locale.US, "%.2f", result.peakCohesion)} kPa", col1LabelX, resultValueX, currentY)
            currentY += rowHeight
            
            drawResultRow(canvas, "Friction Angle (φ)", "${String.format(Locale.US, "%.2f", result.peakFrictionAngle)}°", col1LabelX, resultValueX, currentY)
            currentY += rowHeight + 15f
            
            canvas.drawLine(marginLeft, currentY - 5f, marginLeft + contentWidth, currentY - 5f, paintLine)
            currentY += 20f
            
            canvas.drawText("RESIDUAL STRENGTH", col1LabelX, currentY, sectionTitlePaint.apply { textSize = 10f })
            currentY += 20f
            
            drawResultRow(canvas, "Residual Cohesion (c')", "${String.format(Locale.US, "%.2f", result.residualCohesion ?: 0.0)} kPa", col1LabelX, resultValueX, currentY)
            currentY += rowHeight
            
            drawResultRow(canvas, "Residual Friction Angle (φ')", "${String.format(Locale.US, "%.2f", result.residualFrictionAngle ?: 0.0)}°", col1LabelX, resultValueX, currentY)
            currentY += 20f

        } ?: run {
            canvas.drawText("No results calculated.", marginLeft + 20f, currentY, labelPaint)
        }
    }

    private fun drawSpecimensTable(canvas: Canvas, x: Float, y: Float, width: Float, report: DirectShearReport): Float {
        val headers = listOf("Specimen", "Normal Stress (kPa)", "Peak Shear (kPa)", "Residual (kPa)")
        val colWidths = floatArrayOf(0.2f, 0.3f, 0.25f, 0.25f)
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
        report.data.specimens.forEachIndexed { i, specimen ->
            val rowRect = RectF(x, currentY, x + width, currentY + rowHeight)
            if (i % 2 == 1) canvas.drawRect(rowRect, paintTableFillOdd)
            canvas.drawRect(rowRect, paintLine)
            
            currentX = x
            val rowData = listOf(
                "Spec. ${specimen.id}",
                specimen.normalStress,
                specimen.peakShearStress,
                specimen.residualShearStress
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
