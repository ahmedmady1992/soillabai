package com.example.soillab.reports.engine.renderers

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import com.example.soillab.specificgravity.GsTestType
import com.example.soillab.specificgravity.SpecificGravityReport
import java.util.*

class SpecificGravityReportRenderer {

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
        textAlign = Paint.Align.RIGHT // Align values to the right
    }

    private val resultPaint = Paint().apply {
        textSize = 14f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }

    fun render(canvas: Canvas, yPos: Float, contentWidth: Float, report: SpecificGravityReport) {
        var currentY = yPos
        // Define column positions
        val col1LabelX = 40f
        val col1ValueX = 270f 
        
        val col2LabelX = contentWidth / 2f + 30f
        val col2ValueX = contentWidth - 40f 

        val rowHeight = 22f // Increased row height slightly

        // Draw Data Section
        canvas.drawText("DATA", 40f, currentY, sectionTitlePaint)
        currentY += 25f

        if (report.testType == GsTestType.FINE_SOIL) {
            val data = report.fineSoilData
            
            // Row 1
            drawRow(canvas, "Test Temp (°C):", data.temperature.toString(), col1LabelX, col1ValueX, currentY)
            currentY += rowHeight

            // Row 2
            drawRow(canvas, "Mass of Pycnometer (g):", data.massPycnometer, col1LabelX, col1ValueX, currentY)
            drawRow(canvas, "Mass Pycnometer+Soil (g):", data.massPycnometerSoil, col2LabelX, col2ValueX, currentY)
            currentY += rowHeight

            // Row 3
            drawRow(canvas, "Mass Pyc+Soil+Water (g):", data.massPycnometerSoilWater, col1LabelX, col1ValueX, currentY)
            drawRow(canvas, "Mass Pyc+Water (g):", data.massPycnometerWater, col2LabelX, col2ValueX, currentY)
            currentY += rowHeight

        } else {
            val data = report.coarseSoilData
            
            drawRow(canvas, "Mass Oven-Dry (g):", data.massDry, col1LabelX, col1ValueX, currentY)
            currentY += rowHeight
            
            drawRow(canvas, "Mass SSD (g):", data.massSSD, col1LabelX, col1ValueX, currentY)
            currentY += rowHeight
            
            drawRow(canvas, "Mass Submerged (g):", data.massSubmerged, col1LabelX, col1ValueX, currentY)
            currentY += rowHeight
        }

        currentY += 20f

        // Draw Results Section
        canvas.drawText("RESULTS", 40f, currentY, sectionTitlePaint)
        currentY += 25f

        report.result?.let { result ->
            if (report.testType == GsTestType.FINE_SOIL) {
                drawRow(canvas, "Gs at Test Temp (Gt):", String.format(Locale.US, "%.3f", result.specificGravityAtTempT), col1LabelX, col1ValueX, currentY)
                drawRow(canvas, "Correction Factor (K):", String.format(Locale.US, "%.4f", result.correctionFactorK), col2LabelX, col2ValueX, currentY)
                currentY += 35f
                val resultText = "Specific Gravity at 20°C (Gs) = ${String.format(Locale.US, "%.3f", result.specificGravityAt20C)}"
                canvas.drawText(resultText, 40f, currentY, resultPaint)
            } else {
                // Coarse Aggregate Results (ASTM C127) - Single Column to prevent overlap
                val singleColValueX = contentWidth - 40f
                
                drawRow(canvas, "Bulk Specific Gravity (Oven-Dry):", String.format(Locale.US, "%.3f", result.bulkSpecificGravity ?: 0.0), col1LabelX, singleColValueX, currentY)
                currentY += rowHeight
                
                drawRow(canvas, "Bulk Specific Gravity (SSD):", String.format(Locale.US, "%.3f", result.bulkSpecificGravitySSD ?: 0.0), col1LabelX, singleColValueX, currentY)
                currentY += rowHeight
                
                drawRow(canvas, "Apparent Specific Gravity:", String.format(Locale.US, "%.3f", result.apparentSpecificGravity ?: 0.0), col1LabelX, singleColValueX, currentY)
                currentY += rowHeight
                
                drawRow(canvas, "Absorption (%):", String.format(Locale.US, "%.2f", result.absorptionPercent ?: 0.0), col1LabelX, singleColValueX, currentY)
                currentY += 20f
            }
        }
    }

    private fun drawRow(canvas: Canvas, label: String, value: String, labelX: Float, valueX: Float, y: Float) {
        canvas.drawText(label, labelX, y, labelPaint)
        canvas.drawText(value, valueX, y, valuePaint)
    }
}
