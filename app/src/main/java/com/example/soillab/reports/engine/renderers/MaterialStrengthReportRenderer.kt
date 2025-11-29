package com.example.soillab.reports.engine.renderers

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import com.example.soillab.strength.MaterialStrengthData
import com.example.soillab.strength.StrengthTestType
import java.util.Locale

class MaterialStrengthReportRenderer {

    private val paintSectionTitle = Paint().apply {
        color = Color.BLACK
        textSize = 12f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        textAlign = Paint.Align.LEFT
        isAntiAlias = true
    }

    private val paintLabel = Paint().apply {
        color = Color.DKGRAY
        textSize = 9f
        textAlign = Paint.Align.LEFT
        isAntiAlias = true
    }

    private val paintValue = Paint().apply {
        color = Color.BLACK
        textSize = 10f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        textAlign = Paint.Align.LEFT
        isAntiAlias = true
    }

    private val paintResultValue = Paint().apply {
        color = Color.rgb(0, 100, 0) // Dark Green
        textSize = 16f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
        isAntiAlias = true
    }

    private val paintResultLabel = Paint(paintResultValue).apply {
        textSize = 11f
        color = Color.DKGRAY
    }

    private val paintLine = Paint().apply {
        color = Color.LTGRAY
        strokeWidth = 1f
    }

    fun render(canvas: Canvas, startY: Float, width: Float, testType: StrengthTestType, data: MaterialStrengthData, result: Double, unit: String) {
        var currentY = startY
        val title = if (testType == StrengthTestType.UCS) "Unconfined Compressive Strength (UCS)" else "Indirect Tensile Strength (ITS)"

        // --- Title ---
        canvas.drawText(title, 40f, currentY, paintSectionTitle)
        currentY += 30

        // --- Input Data Section ---
        canvas.drawLine(40f, currentY, 40f + width, currentY, paintLine)
        currentY += 15

        val col1X = 50f
        val col2X = 250f
        
        drawLabelValue(canvas, "Sample Diameter", "${data.sampleDiameter} mm", col1X, currentY)
        drawLabelValue(canvas, "Sample Height", "${data.sampleHeight} mm", col2X, currentY)
        currentY += 25
        drawLabelValue(canvas, "Peak Load", "${data.peakLoad} kN", col1X, currentY)
        if (testType == StrengthTestType.UCS) {
            drawLabelValue(canvas, "Deformation at Peak", "${data.deformationAtPeak} mm", col2X, currentY)
        }
        
        currentY += 25
        canvas.drawLine(40f, currentY, 40f + width, currentY, paintLine)
        currentY += 50

        // --- Result Section ---
        val resultX = (40f + width) / 2
        canvas.drawText(title, resultX, currentY, paintResultLabel)
        currentY += 25
        val formattedResult = String.format(Locale.US, "%.2f", result)
        canvas.drawText(formattedResult, resultX, currentY, paintResultValue)
        currentY += 15
        canvas.drawText(unit, resultX, currentY, paintResultLabel)
    }

    private fun drawLabelValue(canvas: Canvas, label: String, value: String, x: Float, y: Float) {
        canvas.drawText(label, x, y, paintLabel)
        canvas.drawText(value, x, y + 12, paintValue)
    }
}