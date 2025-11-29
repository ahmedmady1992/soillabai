package com.example.soillab.reports.engine.renderers

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import com.example.soillab.directshear.DirectShearReport
import java.util.Locale

class DirectShearReportRenderer {

    private val paintText = Paint().apply {
        color = Color.BLACK
        textSize = 10f
        isAntiAlias = true
    }
    private val paintTextBold = Paint(paintText).apply { isFakeBoldText = true }
    private val paintLine = Paint().apply {
        color = Color.DKGRAY
        strokeWidth = 0.5f
        style = Paint.Style.STROKE
    }
    private val paintHeaderBg = Paint().apply {
        color = Color.parseColor("#37474F")
        style = Paint.Style.FILL
    }
    private val paintTableHeader = Paint(paintTextBold).apply { color = Color.WHITE }
    private val paintResult = Paint(paintTextBold).apply { textSize = 12f }

    fun render(canvas: Canvas, top: Float, contentWidth: Float, report: DirectShearReport) {
        var currentY = top + 10f
        val left = 40f
        val right = left + contentWidth

        // General Data
        currentY = drawGeneralInfo(canvas, left, currentY, report)

        // Specimens Table
        currentY = drawSpecimensTable(canvas, left, currentY, contentWidth, report)

        // Results Section
        report.result?.let {
            currentY = drawResults(canvas, left, right, currentY, it)
        }
        
        // Chart Placeholder
        drawChartPlaceholder(canvas, left, currentY + 20f, contentWidth)
    }

    private fun drawGeneralInfo(canvas: Canvas, x: Float, y: Float, report: DirectShearReport): Float {
        canvas.drawText("Sample Type:", x, y, paintTextBold)
        canvas.drawText(report.data.sampleType, x + 100, y, paintText)
        
        canvas.drawText("Diameter (mm):", x + 250, y, paintTextBold)
        canvas.drawText(report.data.sampleDiameter, x + 350, y, paintText)
        
        canvas.drawText("Height (mm):", x + 400, y, paintTextBold)
        canvas.drawText(report.data.sampleHeight, x + 480, y, paintText)
        
        return y + 25f
    }

    private fun drawSpecimensTable(canvas: Canvas, x: Float, y: Float, width: Float, report: DirectShearReport): Float {
        val headers = listOf("Specimen", "Normal Stress (kPa)", "Peak Shear (kPa)", "Residual Shear (kPa)")
        val colWidths = floatArrayOf(0.2f, 0.3f, 0.25f, 0.25f)
        var currentY = y
        val rowHeight = 20f

        // Header
        val headerY = currentY + rowHeight
        canvas.drawRect(x, currentY, x + width, headerY, paintHeaderBg)
        var currentX = x
        headers.forEachIndexed { index, header ->
            canvas.drawText(header, currentX + 5, headerY - 6, paintTableHeader)
            currentX += width * colWidths[index]
        }
        currentY = headerY

        // Rows
        report.data.specimens.forEach { specimen ->
            val rowBottom = currentY + rowHeight
            currentX = x
            val rowData = listOf(
                "Specimen ${specimen.id}",
                specimen.normalStress,
                specimen.peakShearStress,
                specimen.residualShearStress
            )
            rowData.forEachIndexed { colIndex, data ->
                canvas.drawText(data, currentX + 5, rowBottom - 6, paintText)
                currentX += width * colWidths[colIndex]
            }
            canvas.drawLine(x, rowBottom, x + width, rowBottom, paintLine)
            currentY = rowBottom
        }
        
        // Borders
        currentX = x
        canvas.drawRect(x, y, x + width, currentY, paintLine)
        colWidths.forEach { w ->
            currentX += width * w
            canvas.drawLine(currentX, y, currentX, currentY, paintLine)
        }

        return currentY + 20f
    }

    private fun drawResults(canvas: Canvas, left: Float, right: Float, y: Float, result: com.example.soillab.directshear.DirectShearResult): Float {
        val mid = left + (right - left) / 2
        var currentY = y
        
        // Peak Parameters
        canvas.drawText("Peak Strength Parameters:", left, currentY, paintTextBold)
        currentY += 20f
        canvas.drawText("Cohesion (c):", left + 20, currentY, paintText)
        canvas.drawText("${String.format(Locale.US, "%.2f", result.peakCohesion)} kPa", left + 120, currentY, paintResult)
        
        canvas.drawText("Friction Angle (φ):", mid, currentY, paintText)
        canvas.drawText("${String.format(Locale.US, "%.2f", result.peakFrictionAngle)}°", mid + 100, currentY, paintResult)
        
        currentY += 30f
        
        // Residual Parameters (if available)
        if (result.residualCohesion != null) {
            canvas.drawText("Residual Strength Parameters:", left, currentY, paintTextBold)
            currentY += 20f
            canvas.drawText("Cohesion (c'):", left + 20, currentY, paintText)
            canvas.drawText("${String.format(Locale.US, "%.2f", result.residualCohesion)} kPa", left + 120, currentY, paintText)
            
            canvas.drawText("Friction Angle (φ'):", mid, currentY, paintText)
            canvas.drawText("${String.format(Locale.US, "%.2f", result.residualFrictionAngle)}°", mid + 100, currentY, paintText)
            currentY += 20f
        }
        
        return currentY
    }
    
    private fun drawChartPlaceholder(canvas: Canvas, x: Float, y: Float, width: Float) {
        val height = 200f
        val rect = RectF(x, y, x + width, y + height)
        canvas.drawRect(rect, paintLine)
        
        val paintCenter = Paint(paintTextBold).apply { textAlign = Paint.Align.CENTER }
        canvas.drawText("Mohr-Coulomb Failure Envelope", rect.centerX(), rect.centerY(), paintCenter)
    }
}
