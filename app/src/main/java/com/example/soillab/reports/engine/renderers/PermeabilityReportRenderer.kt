package com.example.soillab.reports.engine.renderers

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import com.example.soillab.permeability.PermeabilityData
import com.example.soillab.permeability.PermeabilityTestType
import java.text.DecimalFormat
import java.util.Locale

class PermeabilityReportRenderer {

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
    
    private val paintResultLabel = Paint(paintResultValue).apply{
        textSize = 11f
        color = Color.DKGRAY
    }
    
     private val paintLine = Paint().apply {
        color = Color.LTGRAY
        strokeWidth = 1f
    }

    fun render(canvas: Canvas, startY: Float, width: Float, testType: PermeabilityTestType, data: PermeabilityData, result: Double) {
        var currentY = startY

        // --- Title ---
        val title = if (testType == PermeabilityTestType.CONSTANT_HEAD) "Constant Head Permeability Test (ASTM D2434)" else "Falling Head Permeability Test (ASTM D5084)"
        canvas.drawText(title, 40f, currentY, paintSectionTitle)
        currentY += 30

        // --- Input Data Section ---
        canvas.drawLine(40f, currentY, 40f + width, currentY, paintLine)
        currentY += 15
        
        val col1X = 50f
        val col2X = 200f
        val col3X = 350f
        
        if (testType == PermeabilityTestType.CONSTANT_HEAD) {
            drawLabelValue(canvas, "Sample Length (L)", "${data.constHeadSampleLength} cm", col1X, currentY)
            drawLabelValue(canvas, "Sample Area (A)", "${data.constHeadSampleArea} cm²", col2X, currentY)
            drawLabelValue(canvas, "Constant Head (h)", "${data.constHeadHeadDiff} cm", col3X, currentY)
            currentY += 25
            drawLabelValue(canvas, "Time (t)", "${data.constHeadTime} sec", col1X, currentY)
            drawLabelValue(canvas, "Quantity (Q)", "${data.constHeadQuantity} cm³", col2X, currentY)
        } else {
             drawLabelValue(canvas, "Sample Length (L)", "${data.fallHeadSampleLength} cm", col1X, currentY)
             drawLabelValue(canvas, "Sample Area (A)", "${data.fallHeadSampleArea} cm²", col2X, currentY)
             drawLabelValue(canvas, "Standpipe Area (a)", "${data.fallHeadStandpipeArea} cm²", col3X, currentY)
             currentY += 25
             drawLabelValue(canvas, "Initial Head (h1)", "${data.fallHeadInitialHead} cm", col1X, currentY)
             drawLabelValue(canvas, "Final Head (h2)", "${data.fallHeadFinalHead} cm", col2X, currentY)
             drawLabelValue(canvas, "Time (t)", "${data.fallHeadTime} sec", col3X, currentY)
        }
        currentY += 25
        canvas.drawLine(40f, currentY, 40f + width, currentY, paintLine)
        currentY += 50

        // --- Result Section ---
        val resultX = (40f + width) / 2
        canvas.drawText("Coefficient of Permeability (K)", resultX, currentY, paintResultLabel)
        currentY += 25
        val formattedResult = String.format(Locale.US, "%.2E", result)
        canvas.drawText(formattedResult, resultX, currentY, paintResultValue)
        currentY+= 15
         canvas.drawText("cm/s", resultX, currentY, paintResultLabel)
    }

    private fun drawLabelValue(canvas: Canvas, label: String, value: String, x: Float, y: Float) {
        canvas.drawText(label, x, y, paintLabel)
        canvas.drawText(value, x, y + 12, paintValue)
    }
}