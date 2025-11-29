package com.example.soillab.reports.engine.renderers

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import com.example.soillab.unconfined.UnconfinedTestReport
import java.util.Locale

class UnconfinedReportRenderer {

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
        strokeWidth = 1f
        style = Paint.Style.STROKE
        isAntiAlias = true
    }

    private val paintTableFillOdd = Paint().apply {
        color = Color.parseColor("#F9F9F9")
        style = Paint.Style.FILL
    }

    fun render(canvas: Canvas, yPos: Float, contentWidth: Float, report: UnconfinedTestReport) {
        var currentY = yPos
        val marginLeft = 40f
        
        // --- SPECIMEN DATA ---
        canvas.drawText("SPECIMEN DATA", marginLeft, currentY, sectionTitlePaint)
        currentY += 25f

        val col1LabelX = marginLeft + 10f
        val col1ValueX = marginLeft + (contentWidth * 0.45f)
        val col2LabelX = marginLeft + (contentWidth * 0.55f)
        val col2ValueX = marginLeft + contentWidth - 10f
        val rowHeight = 22f

        drawRow(canvas, "Sample Diameter (mm)", report.data.sampleDiameter, col1LabelX, col1ValueX, currentY)
        drawRow(canvas, "Sample Height (mm)", report.data.sampleHeight, col2LabelX, col2ValueX, currentY)
        currentY += rowHeight

        drawRow(canvas, "Sample Mass (g)", report.data.sampleMass, col1LabelX, col1ValueX, currentY)
        drawRow(canvas, "Max Load (N)", report.data.maxLoad, col2LabelX, col2ValueX, currentY)
        currentY += rowHeight

        drawRow(canvas, "Axial Deformation (mm)", report.data.axialDeformation, col1LabelX, col1ValueX, currentY)
        currentY += 30f

        // --- RESULTS ---
        canvas.drawText("TEST RESULTS (ASTM D2166)", marginLeft, currentY, sectionTitlePaint)
        currentY += 25f

        report.result?.let { result ->
            val resultValueX = marginLeft + contentWidth - 20f
            
            drawResultRow(canvas, "Initial Area (cm²)", String.format(Locale.US, "%.2f", result.sampleArea * 10000), col1LabelX, resultValueX, currentY)
            currentY += rowHeight
            
            drawResultRow(canvas, "Corrected Area (cm²)", String.format(Locale.US, "%.2f", result.correctedArea * 10000), col1LabelX, resultValueX, currentY)
            currentY += rowHeight
            
            drawResultRow(canvas, "Axial Strain (%)", String.format(Locale.US, "%.2f", result.axialStrain), col1LabelX, resultValueX, currentY)
            currentY += rowHeight + 10f
            
            canvas.drawLine(marginLeft, currentY - 5f, marginLeft + contentWidth, currentY - 5f, paintLine)
            
            // Primary Results
            canvas.drawText("UCS (Qu)", col1LabelX, currentY + 15f, resultPaint)
            val quStr = "${String.format(Locale.US, "%.2f", result.unconfinedCompressiveStrength)} kPa"
            canvas.drawText(quStr, resultValueX, currentY + 15f, resultPaint.apply { textAlign = Paint.Align.RIGHT })
            
            currentY += 25f
            resultPaint.textAlign = Paint.Align.LEFT
            canvas.drawText("Shear Strength (Su)", col1LabelX, currentY + 15f, resultPaint)
            val suStr = "${String.format(Locale.US, "%.2f", result.shearStrength)} kPa"
            canvas.drawText(suStr, resultValueX, currentY + 15f, resultPaint.apply { textAlign = Paint.Align.RIGHT })
            resultPaint.textAlign = Paint.Align.LEFT

        } ?: run {
            canvas.drawText("No results calculated.", marginLeft + 20f, currentY, labelPaint)
        }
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
