package com.example.soillab.reports.engine.renderers

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import com.example.soillab.relativesandtest.RelativeDensityReport
import java.util.Locale

class RelativeDensityReportRenderer {

    private val paintLabel = Paint().apply { 
        textSize = 10f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        isAntiAlias = true
    }
    
    private val paintValue = Paint().apply { 
        textSize = 10f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        textAlign = Paint.Align.RIGHT
        isAntiAlias = true
    }
    
    private val paintSectionHeader = Paint().apply { 
        textSize = 12f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        color = ReportColors.HEADING_COLOR 
        isAntiAlias = true
    }
    
    private val paintLine = Paint().apply { 
        color = ReportColors.LINE_COLOR
        strokeWidth = 1f 
        isAntiAlias = true
    }

    private val paintPrimaryResult = Paint().apply { 
        textSize = 15f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        isAntiAlias = true
    }

    private val marginLeft = 40f

    fun render(canvas: Canvas, yPos: Float, contentWidth: Float, report: RelativeDensityReport) {
        var currentY = yPos

        // Define column layout
        val col1LabelX = marginLeft + 10f
        val col1ValueX = marginLeft + (contentWidth * 0.45f)
        
        val col2LabelX = marginLeft + (contentWidth * 0.55f)
        val col2ValueX = marginLeft + contentWidth - 10f

        val rowHeight = 25f

        // Section: TEST DATA
        canvas.drawText("TEST DATA", marginLeft, currentY, paintSectionHeader)
        currentY += 8f
        canvas.drawLine(marginLeft, currentY, marginLeft + contentWidth, currentY, paintLine)
        currentY += 20f

        drawRow(canvas, currentY, "Wet Soil + Container (g)", report.data.wetSoilContainer, col1LabelX, col1ValueX)
        drawRow(canvas, currentY, "Container Weight (g)", report.data.containerWeight, col2LabelX, col2ValueX)
        currentY += rowHeight

        drawRow(canvas, currentY, "Dry Soil Weight (g)", report.data.drySoilWeight, col1LabelX, col1ValueX)
        drawRow(canvas, currentY, "Volume (cc)", report.data.volume, col2LabelX, col2ValueX)
        currentY += rowHeight

        drawRow(canvas, currentY, "Max Density (g/cc)", report.data.maxDensity, col1LabelX, col1ValueX)
        drawRow(canvas, currentY, "Min Density (g/cc)", report.data.minDensity, col2LabelX, col2ValueX)
        currentY += rowHeight

        drawRow(canvas, currentY, "Required Rel. Density (%)", report.data.requiredCompaction, col1LabelX, col1ValueX)
        currentY += rowHeight

        // Section: RESULTS
        currentY += 30f
        canvas.drawText("CALCULATED RESULTS", marginLeft, currentY, paintSectionHeader)
        currentY += 8f
        canvas.drawLine(marginLeft, currentY, marginLeft + contentWidth, currentY, paintLine)
        currentY += 25f

        report.result?.let { result ->
            val resultValueX = marginLeft + contentWidth - 20f
            
            drawResultRow(canvas, currentY, "Moisture Content", String.format(Locale.US, "%.1f %%", result.moistureContent), col1LabelX, resultValueX)
            currentY += rowHeight
            
            drawResultRow(canvas, currentY, "Dry Density", String.format(Locale.US, "%.3f g/cc", result.dryDensity), col1LabelX, resultValueX)
            currentY += rowHeight + 10f
            
            canvas.drawLine(marginLeft, currentY - 5f, marginLeft + contentWidth, currentY - 5f, paintLine)
            
            val resultColor = if (result.isPass) ReportColors.PASS_COLOR else ReportColors.FAIL_COLOR
            paintPrimaryResult.color = resultColor
            
            canvas.drawText("Relative Density (Dr)", col1LabelX, currentY + 10f, paintPrimaryResult)
            
            val originalAlign = paintPrimaryResult.textAlign
            paintPrimaryResult.textAlign = Paint.Align.RIGHT
            canvas.drawText(String.format(Locale.US, "%.1f %%", result.relativeDensity), resultValueX, currentY + 10f, paintPrimaryResult)
            paintPrimaryResult.textAlign = originalAlign

        } ?: run {
            canvas.drawText("No results calculated.", marginLeft + 20f, currentY, paintLabel)
        }
    }

    private fun drawRow(canvas: Canvas, y: Float, label: String, value: String, labelX: Float, valueX: Float) {
        canvas.drawText(label, labelX, y, paintLabel)
        canvas.drawText(value, valueX, y, paintValue)
    }
    
    private fun drawResultRow(canvas: Canvas, y: Float, label: String, value: String, labelX: Float, valueX: Float) {
        val originalAlign = paintValue.textAlign
        canvas.drawText(label, labelX, y, paintLabel)
        canvas.drawText(value, valueX, y, paintValue)
    }
}
