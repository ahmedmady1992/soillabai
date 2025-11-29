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
    private val SUMMARY_BOX_HEIGHT = 120f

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

    fun renderPageOne(canvas: Canvas, startY: Float, width: Float, data: HydrometerData, result: HydrometerResult) {
        var currentY = startY
        val margin = 40f

        // Draw basic test data at top like Sieve report
        paintTextBold.textAlign = Paint.Align.LEFT
        canvas.drawText("Mass of Dry Soil (Ws): ${data.soilWeight} g", margin, currentY + 10f, paintTextBold)
        
        paintTextNormal.textAlign = Paint.Align.RIGHT
        canvas.drawText("Specific Gravity (Gs): ${data.specificGravity}", margin + width, currentY + 10f, paintTextNormal)
        
        currentY += 25f

        // Results Table
        drawDataTable(canvas, currentY, width, result)
    }

    fun renderPageTwo(canvas: Canvas, startY: Float, width: Float, data: HydrometerData, result: HydrometerResult) {
        var currentY = startY
        
        // Distribution Chart
        drawDistributionChart(canvas, currentY, width, result)
        currentY += GRAPH_HEIGHT + 50f
        
        // Summary / Parameters Box
        drawSummaryBox(canvas, currentY, width, data)
    }

    private fun drawSummaryBox(canvas: Canvas, y: Float, width: Float, data: HydrometerData) {
        val margin = 40f
        val boxWidth = width
        
        val boxRect = RectF(margin, y, margin + boxWidth, y + SUMMARY_BOX_HEIGHT)
        canvas.drawRect(boxRect, paintBoxBg)
        canvas.drawRect(boxRect, paintLine)

        var currentY = y + 20f
        paintTextTitle.textAlign = Paint.Align.LEFT
        canvas.drawText("TEST SETUP & CORRECTIONS", margin + 15f, currentY, paintTextTitle)
        
        currentY += 25f
        val col1 = margin + 15f
        val col2 = margin + boxWidth * 0.5f

        paintTextBold.textAlign = Paint.Align.LEFT
        paintTextNormal.textAlign = Paint.Align.LEFT

        canvas.drawText("Hydrometer Type:", col1, currentY, paintTextBold)
        canvas.drawText(data.hydrometerType.name, col1 + 130f, currentY, paintTextNormal)

        canvas.drawText("Test Temperature:", col2, currentY, paintTextBold)
        canvas.drawText("${data.testTemperature} °C", col2 + 130f, currentY, paintTextNormal)

        currentY += 20f
        canvas.drawText("Dispersing Agent Corr.:", col1, currentY, paintTextBold)
        canvas.drawText(data.dispersingAgentCorrection, col1 + 130f, currentY, paintTextNormal)

        canvas.drawText("Meniscus Correction:", col2, currentY, paintTextBold)
        canvas.drawText(data.meniscusCorrection, col2 + 130f, currentY, paintTextNormal)

        currentY += 20f
        canvas.drawText("Zero Correction:", col1, currentY, paintTextBold)
        canvas.drawText(data.zeroCorrection, col1 + 130f, currentY, paintTextNormal)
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
             
             val label = String.format(Locale.US, "%.3f", currentVal)
             if (isPowerOfTen(currentVal)) {
                 canvas.drawText(label, xPos, graphBottom + 12f, paintTextSmall)
             }
             currentVal *= 10.0
        }

        // Minor grid lines
        currentVal = xMin
        for (cycle in 0..2) {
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
        
        points.sortedByDescending { it.particleDiameter }.forEach { p ->
             if (p.particleDiameter in (xMin*0.9).. (xMax*1.1)) {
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
        val ratio = (logMax - logVal) / logRange
        return (left + (ratio * width)).toFloat()
    }

    private fun isPowerOfTen(value: Double): Boolean {
        val log = log10(value)
        return kotlin.math.abs(log - kotlin.math.round(log)) < 0.0001
    }
}
