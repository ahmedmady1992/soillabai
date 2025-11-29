package com.example.soillab.reports.engine.renderers

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import com.example.soillab.permeability.PermeabilityReport
import com.example.soillab.permeability.PermeabilityTestType
import java.util.*

class PermeabilityReportRenderer {
    private val sectionTitlePaint = Paint().apply {
        textSize = 12f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }

    private val labelPaint = Paint().apply {
        textSize = 10f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }

    private val valuePaint = Paint().apply {
        textSize = 10f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        textAlign = Paint.Align.RIGHT
    }

    private val resultPaint = Paint().apply {
        textSize = 14f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }

    fun render(canvas: Canvas, yPos: Float, contentWidth: Float, report: PermeabilityReport) {
        var currentY = yPos
        
        // Define column positions
        val col1LabelX = 40f
        val col1ValueX = 270f // Right aligned value for col 1
        
        val col2LabelX = contentWidth / 2f + 30f
        val col2ValueX = contentWidth - 40f // Right aligned value for col 2

        val rowHeight = 25f // Increased row height for better readability

        // Draw Data Section
        canvas.drawText("DATA", 40f, currentY, sectionTitlePaint)
        currentY += 30f

        if (report.testType == PermeabilityTestType.CONSTANT_HEAD) {
            val data = report.data
            
            drawRow(canvas, "Sample Length, L (cm):", data.constHeadSampleLength, col1LabelX, col1ValueX, currentY)
            drawRow(canvas, "Sample Area, A (cm²):", data.constHeadSampleArea, col2LabelX, col2ValueX, currentY)
            currentY += rowHeight

            drawRow(canvas, "Head Difference, h (cm):", data.constHeadHeadDiff, col1LabelX, col1ValueX, currentY)
            drawRow(canvas, "Time, t (s):", data.constHeadTime, col2LabelX, col2ValueX, currentY)
            currentY += rowHeight

            drawRow(canvas, "Quantity of Flow, Q (cm³):", data.constHeadQuantity, col1LabelX, col1ValueX, currentY)
            currentY += rowHeight

        } else {
            val data = report.data
            
            drawRow(canvas, "Sample Length, L (cm):", data.fallHeadSampleLength, col1LabelX, col1ValueX, currentY)
            drawRow(canvas, "Sample Area, A (cm²):", data.fallHeadSampleArea, col2LabelX, col2ValueX, currentY)
            currentY += rowHeight

            drawRow(canvas, "Standpipe Area, a (cm²):", data.fallHeadStandpipeArea, col1LabelX, col1ValueX, currentY)
            drawRow(canvas, "Time, t (s):", data.fallHeadTime, col2LabelX, col2ValueX, currentY)
            currentY += rowHeight

            drawRow(canvas, "Initial Head, h1 (cm):", data.fallHeadInitialHead, col1LabelX, col1ValueX, currentY)
            drawRow(canvas, "Final Head, h2 (cm):", data.fallHeadFinalHead, col2LabelX, col2ValueX, currentY)
            currentY += rowHeight
        }

        currentY += 20f

        // Draw Results Section
        canvas.drawText("RESULTS", 40f, currentY, sectionTitlePaint)
        currentY += 35f

        report.result?.let {
            val resultText = "Coefficient of Permeability, K = ${String.format(Locale.US, "%.2E", it.permeability)} cm/s"
            canvas.drawText(resultText, 40f, currentY, resultPaint)
        }
    }

    private fun drawRow(canvas: Canvas, label: String, value: String, labelX: Float, valueX: Float, y: Float) {
        canvas.drawText(label, labelX, y, labelPaint)
        canvas.drawText(value, valueX, y, valuePaint)
    }
}
