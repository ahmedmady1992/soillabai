package com.example.soillab.reports.engine.renderers

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import com.example.soillab.hydrometer.HydrometerData
import com.example.soillab.hydrometer.HydrometerResult
import java.util.Locale
import kotlin.math.log10

class HydrometerReportRenderer {

    // --- Configuration ---
    private val TABLE_HEADER_HEIGHT = 28f
    private val TABLE_ROW_HEIGHT = 22f
    private val GRAPH_HEIGHT = 280f
    private val SUMMARY_BOX_HEIGHT = 100f

    // --- Paints ---
    private val paintTextTitle = Paint().apply {
        color = Color.BLACK
        textSize = 12f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        isAntiAlias = true
    }

    private val paintTextNormal = Paint().apply {
        color = Color.BLACK
        textSize = 10f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        isAntiAlias = true
    }

    private val paintTextBold = Paint().apply {
        color = Color.BLACK
        textSize = 10f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        isAntiAlias = true
    }

    private val paintTextSmall = Paint().apply {
        color = Color.DKGRAY
        textSize = 8f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        textAlign = Paint.Align.CENTER
        isAntiAlias = true
    }

    private val paintLine = Paint().apply {
        color = Color.BLACK
        strokeWidth = 1f
        style = Paint.Style.STROKE
        isAntiAlias = true
    }

    private val paintGridMajor = Paint().apply {
        color = Color.LTGRAY
        strokeWidth = 0.8f
        style = Paint.Style.STROKE
    }

    private val paintGridMinor = Paint().apply {
        color = Color.parseColor("#EAEAEA")
        strokeWidth = 0.4f
        style = Paint.Style.STROKE
    }

    private val paintCurve = Paint().apply {
        color = Color.BLUE
        strokeWidth = 2.0f
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
        isAntiAlias = true
    }

    private val paintPoint = Paint().apply {
        color = Color.RED
        style = Paint.Style.FILL
        isAntiAlias = true
    }

    private val paintTableFillOdd = Paint().apply {
        color = Color.parseColor("#F9F9F9")
        style = Paint.Style.FILL
    }

    private val paintBoxBg = Paint().apply {
        color = Color.parseColor("#F0F4F8")
        style = Paint.Style.FILL
    }

    fun render(canvas: Canvas, startY: Float, width: Float, data: HydrometerData, result: HydrometerResult) {
        var currentY = startY

        // 1. Summary Box
        drawSummaryBox(canvas, currentY, width, data)
        currentY += SUMMARY_BOX_HEIGHT + 25f

        // 2. Chart (Particle Size Distribution)
        drawDistributionChart(canvas, currentY, width, result)
        currentY += GRAPH_HEIGHT + 25f

        // 3. Data Table
        drawDataTable(canvas, currentY, width, result)
    }

    private fun drawSummaryBox(canvas: Canvas, y: Float, width: Float, data: HydrometerData) {
        val rect = RectF(40f, y, 40f + width, y + SUMMARY_BOX_HEIGHT)
        canvas.drawRect(rect, paintBoxBg)
        canvas.drawRect(rect, paintLine)

        var currentY = y + 25f
        val leftMargin = 55f
        val col1 = leftMargin
        val col2 = leftMargin + width * 0.5f

        // Title
        paintTextTitle.textAlign = Paint.Align.LEFT
        canvas.drawText("TEST PARAMETERS", col1, currentY, paintTextTitle)
        currentY += 25f

        // Row 1
        paintTextBold.textAlign = Paint.Align.LEFT
        canvas.drawText("Hydrometer Type:", col1, currentY, paintTextBold)
        paintTextNormal.textAlign = Paint.Align.LEFT
        canvas.drawText(data.hydrometerType.name, col1 + 120f, currentY, paintTextNormal)

        canvas.drawText("Specific Gravity (Gs):", col2, currentY, paintTextBold)
        canvas.drawText(data.specificGravity, col2 + 130f, currentY, paintTextNormal)
        
        currentY += 20f

        // Row 2
        canvas.drawText("Soil Weight (Ws):", col1, currentY, paintTextBold)
        canvas.drawText("${data.soilWeight} g", col1 + 120f, currentY, paintTextNormal)

        canvas.drawText("Test Temp:", col2, currentY, paintTextBold)
        canvas.drawText("${data.testTemperature} °C", col2 + 130f, currentY, paintTextNormal)

        currentY += 20f

        // Row 3
        canvas.drawText("Dispersing Agent:", col1, currentY, paintTextBold)
        canvas.drawText(data.dispersingAgentCorrection, col1 + 120f, currentY, paintTextNormal)

        canvas.drawText("Zero Correction:", col2, currentY, paintTextBold)
        canvas.drawText(data.zeroCorrection, col2 + 130f, currentY, paintTextNormal)
    }

    private fun drawDistributionChart(canvas: Canvas, topY: Float, width: Float, result: HydrometerResult) {
        val margin = 40f
        val graphLeft = margin + 35f
        val graphRight = margin + width - 10f
        val graphBottom = topY + GRAPH_HEIGHT
        val graphTop = topY + 25f
        val graphWidth = graphRight - graphLeft
        val graphHeight = graphBottom - graphTop

        paintTextTitle.textAlign = Paint.Align.CENTER
        canvas.drawText("PARTICLE SIZE DISTRIBUTION CURVE (HYDROMETER)", margin + width / 2, topY + 12f, paintTextTitle)

        val graphRect = RectF(graphLeft, graphTop, graphRight, graphBottom)
        canvas.drawRect(graphRect, paintLine)

        // Log Scale X-Axis (0.1 to 0.001 usually for Hydrometer)
        // Let's adapt based on data, but typically 0.1 to 0.001 mm
        val xMax = 0.1
        val xMin = 0.001
        val logMax = log10(xMax)
        val logMin = log10(xMin)
        val logRange = logMax - logMin

        // Draw Grid Lines (Log Scale)
        var currentVal = xMin
        while (currentVal <= xMax * 1.01) {
             val xPos = getXPos(currentVal, graphLeft, graphWidth, logMax, logRange)
             canvas.drawLine(xPos, graphTop, xPos, graphBottom, paintGridMajor)
             
             // Label Major ticks (0.001, 0.01, 0.1)
             val label = if (currentVal >= 0.001) String.format(Locale.US, "%.3f", currentVal) else String.format(Locale.US, "%.4f", currentVal)
             // Only label major powers of 10
             if (isPowerOfTen(currentVal)) {
                 canvas.drawText(label, xPos, graphBottom + 12f, paintTextSmall)
             }
             currentVal *= 10.0
        }

        // Minor grid lines
        currentVal = xMin
        for (cycle in 0..2) { // 0.001 -> 0.01 -> 0.1
             val base = currentVal
             for (i in 2..9) {
                 val value = base * i
                 if (value > xMax) break
                 val xPos = getXPos(value, graphLeft, graphWidth, logMax, logRange)
                 canvas.drawLine(xPos, graphTop, xPos, graphBottom, paintGridMinor)
             }
             currentVal *= 10.0
        }

        // Y-Axis (Linear 0-100%)
        for (i in 0..10) {
            val value = i * 10
            val yPos = graphBottom - (value.toFloat() / 100f * graphHeight)
            canvas.drawLine(graphLeft, yPos, graphRight, yPos, paintGridMajor)
            
            paintTextSmall.textAlign = Paint.Align.RIGHT
            canvas.drawText(value.toString(), graphLeft - 5f, yPos + 3f, paintTextSmall)
        }

        // Axis Titles
        paintTextNormal.textAlign = Paint.Align.CENTER
        canvas.drawText("Particle Diameter (mm)", graphLeft + graphWidth/2, graphBottom + 28f, paintTextNormal)

        canvas.save()
        canvas.rotate(-90f, graphLeft - 28f, graphTop + graphHeight/2)
        canvas.drawText("Percent Finer (%)", graphLeft - 28f, graphTop + graphHeight/2, paintTextNormal)
        canvas.restore()

        // Plot Data
        val points = result.hydrometerResultPoints
        if (points.isEmpty()) return

        val path = Path()
        var firstPoint = true
        // Sort by Diameter Descending (since X axis is reversed log, effectively)
        // Wait, standard log scale is increasing. Hydrometer usually goes from larger (0.075) to smaller (0.001).
        // My getXPos handles log scale.
        
        points.sortedByDescending { it.particleDiameter }.forEach { p ->
             if (p.particleDiameter in xMin..xMax) {
                 val x = getXPos(p.particleDiameter, graphLeft, graphWidth, logMax, logRange)
                 val y = graphBottom - (p.percentFiner.toFloat() / 100f * graphHeight)
                 
                 if (firstPoint) { path.moveTo(x, y); firstPoint = false } else { path.lineTo(x, y) }
                 canvas.drawCircle(x, y, 3f, paintPoint)
             }
        }
        canvas.drawPath(path, paintCurve)
    }

    private fun drawDataTable(canvas: Canvas, startY: Float, width: Float, result: HydrometerResult): Float {
        var y = startY
        val margin = 40f
        val tableWidth = width
        val startX = margin

        val colWidths = floatArrayOf(0.15f, 0.15f, 0.2f, 0.2f, 0.15f, 0.15f)
        val colX = FloatArray(colWidths.size + 1)
        colX[0] = startX
        for (i in colWidths.indices) {
            colX[i + 1] = colX[i] + (tableWidth * colWidths[i])
        }

        val headerLabels = listOf("Time (min)", "Reading", "Corr. Read.", "Eff. Depth", "Diam. (mm)", "% Finer")

        // Header
        val headerRect = RectF(startX, y, startX + tableWidth, y + TABLE_HEADER_HEIGHT)
        val paintHeaderBg = Paint().apply { color = Color.parseColor("#E0E0E0"); style = Paint.Style.FILL }
        canvas.drawRect(headerRect, paintHeaderBg)
        canvas.drawRect(headerRect, paintLine)

        paintTextBold.textAlign = Paint.Align.CENTER
        for (i in headerLabels.indices) {
            val cellX = colX[i] + (colX[i + 1] - colX[i]) / 2
            canvas.drawText(headerLabels[i], cellX, y + 18f, paintTextBold)
            if (i > 0) canvas.drawLine(colX[i], y, colX[i], y + TABLE_HEADER_HEIGHT, paintLine)
        }
        y += TABLE_HEADER_HEIGHT

        paintTextNormal.textAlign = Paint.Align.CENTER
        result.hydrometerResultPoints.forEachIndexed { index, point ->
            val rowRect = RectF(startX, y, startX + tableWidth, y + TABLE_ROW_HEIGHT)
            if (index % 2 == 1) canvas.drawRect(rowRect, paintTableFillOdd)

            drawCellText(canvas, point.reading.elapsedTime, colX[0], colX[1], y)
            drawCellText(canvas, point.reading.hydrometerReading, colX[1], colX[2], y)
            drawCellText(canvas, String.format(Locale.US, "%.1f", point.correctedReading), colX[2], colX[3], y)
            drawCellText(canvas, String.format(Locale.US, "%.2f", point.effectiveDepth), colX[3], colX[4], y)
            drawCellText(canvas, String.format(Locale.US, "%.4f", point.particleDiameter), colX[4], colX[5], y)
            drawCellText(canvas, String.format(Locale.US, "%.1f", point.percentFiner), colX[5], colX[6], y)

            for (i in 1 until colX.size - 1) {
                canvas.drawLine(colX[i], y, colX[i], y + TABLE_ROW_HEIGHT, paintLine)
            }
            canvas.drawRect(rowRect, paintLine)
            y += TABLE_ROW_HEIGHT
        }

        return y
    }

    private fun drawCellText(canvas: Canvas, text: String, xStart: Float, xEnd: Float, yStart: Float) {
        val x = xStart + (xEnd - xStart) / 2
        val y = yStart + 15f
        canvas.drawText(text, x, y, paintTextNormal)
    }

    private fun getXPos(value: Double, left: Float, width: Float, logMax: Double, logRange: Double): Float {
        val logVal = log10(value.coerceAtLeast(0.0001))
        val ratio = (logMax - logVal) / logRange // Reversed scale: larger values on left (standard for particle size is larger on left? No, usually larger on Left in Geotech)
        // Wait, in Sieve analysis: X axis is usually reversed logarithmic (Largest size on Left).
        // Let's check SieveRenderer.
        // SieveRenderer: val ratio = (logMax - logVal) / logRange. This puts Max (largest) at Left (ratio 0).
        // Hydrometer range is typically 0.075 mm down to 0.001 mm.
        // So Max is 0.1, Min is 0.001.
        // Value 0.1 -> logVal = -1. logMax = -1. ratio = 0. Left.
        // Value 0.001 -> logVal = -3. ratio = (-1 - (-3))/2 = 1. Right.
        // So yes, this formula puts larger particles on left.
        return (left + (ratio * width)).toFloat()
    }

    private fun isPowerOfTen(value: Double): Boolean {
        val log = log10(value)
        return abs(log - kotlin.math.round(log)) < 0.0001
    }
    
    private fun abs(v: Double) = if (v < 0) -v else v
}
