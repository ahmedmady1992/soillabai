package com.example.soillab.reports.engine.renderers

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import com.example.soillab.proctor.ProctorReport
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.floor

class ProctorReportRenderer {

    // --- Configuration ---
    private val TABLE_HEADER_HEIGHT = 25f
    private val TABLE_ROW_HEIGHT = 18f
    private val GRAPH_HEIGHT = 280f
    private val SUMMARY_BOX_HEIGHT = 110f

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

    private val paintCurve = Paint().apply {
        color = Color.BLUE
        strokeWidth = 2.0f
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
        isAntiAlias = true
    }
    
    private val paintZavCurve = Paint().apply {
        color = Color.DKGRAY
        strokeWidth = 1.2f
        style = Paint.Style.STROKE
        pathEffect = android.graphics.DashPathEffect(floatArrayOf(10f, 10f), 0f)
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

    fun renderPageOne(canvas: Canvas, top: Float, contentWidth: Float, report: ProctorReport) {
        var currentY = top

        // 1. Summary Box
        drawSummaryBox(canvas, currentY, contentWidth, report)
        currentY += SUMMARY_BOX_HEIGHT + 20f

        // 2. Chart
        drawProctorChart(canvas, currentY, contentWidth, report)
        currentY += GRAPH_HEIGHT + 30f

        // 3. Data Table
        drawDataTable(canvas, currentY, contentWidth, report)
    }

    private fun drawSummaryBox(canvas: Canvas, y: Float, width: Float, report: ProctorReport) {
        val result = report.result ?: return
        val rect = RectF(40f, y, 40f + width, y + SUMMARY_BOX_HEIGHT)
        
        canvas.drawRect(rect, paintBoxBg)
        canvas.drawRect(rect, paintLine)

        var currentY = y + 20f
        val leftMargin = 50f
        
        // Title
        paintTextTitle.textAlign = Paint.Align.LEFT
        canvas.drawText("ANALYSIS SUMMARY (ASTM D698/D1557)", leftMargin, currentY, paintTextTitle)
        currentY += 25f

        val labelX = leftMargin
        val valueX = leftMargin + 160f
        val labelX2 = leftMargin + width * 0.5f
        val valueX2 = labelX2 + 180f

        paintTextBold.textAlign = Paint.Align.LEFT
        paintTextNormal.textAlign = Paint.Align.LEFT

        // Row 1
        canvas.drawText("Max Dry Density:", labelX, currentY, paintTextBold)
        canvas.drawText("${String.format(Locale.US, "%.3f", result.maxDryDensity)} g/cm³", valueX, currentY, paintTextNormal)

        canvas.drawText("Optimum Moisture:", labelX2, currentY, paintTextBold)
        canvas.drawText("${String.format(Locale.US, "%.1f", result.optimumMoistureContent)} %", valueX2, currentY, paintTextNormal)
        
        currentY += 20f
        
        // Row 2
        canvas.drawText("95% MDD Target:", labelX, currentY, paintTextBold)
        canvas.drawText("${String.format(Locale.US, "%.3f", result.maxDryDensity * 0.95f)} g/cm³", valueX, currentY, paintTextNormal)

        val moldVol = report.parameters.moldVolume.toDoubleOrNull() ?: 0.0
        canvas.drawText("Mold Volume:", labelX2, currentY, paintTextBold)
        canvas.drawText("${String.format(Locale.US, "%.1f", moldVol)} cm³", valueX2, currentY, paintTextNormal)

        currentY += 20f
        
        // Row 3 (Achievable if MC is provided)
        if (result.achievableDryDensity != null) {
             canvas.drawText("Achievable DD (at field MC):", labelX, currentY, paintTextBold)
             canvas.drawText("${String.format(Locale.US, "%.3f", result.achievableDryDensity)} g/cm³", valueX + 30f, currentY, paintTextNormal)
        }
        
        canvas.drawText("Specific Gravity (Gs):", labelX2, currentY, paintTextBold)
        canvas.drawText(report.parameters.specificGravity, valueX2, currentY, paintTextNormal)
    }

    private fun drawProctorChart(canvas: Canvas, topY: Float, width: Float, report: ProctorReport) {
        val margin = 40f
        val graphLeft = margin + 45f
        val graphRight = margin + width - 10f
        val graphBottom = topY + GRAPH_HEIGHT
        val graphTop = topY + 20f
        val graphWidth = graphRight - graphLeft
        val graphHeight = graphBottom - graphTop

        paintTextTitle.textAlign = Paint.Align.CENTER
        canvas.drawText("COMPACTION RELATIONSHIP CURVE", margin + width / 2, topY + 10f, paintTextTitle)

        // Draw Frame
        val graphRect = RectF(graphLeft, graphTop, graphRight, graphBottom)
        canvas.drawRect(graphRect, paintLine)
        
        val points = report.result?.points ?: emptyList()
        val fittedPoints = report.result?.fittedCurvePoints ?: emptyList()
        val zavPoints = report.result?.zavCurvePoints ?: emptyList()
        
        if (points.isEmpty()) return

        // Calculate Bounds
        val allPoints = points + 
                        fittedPoints.map { com.example.soillab.proctor.ProctorDataPoint(it.mc.toDouble(), 0.0, it.dd.toDouble()) } +
                        zavPoints.map { com.example.soillab.proctor.ProctorDataPoint(it.mc.toDouble(), 0.0, it.dd.toDouble()) }
                        
        val minX = floor(allPoints.minOf { it.moistureContent } - 1.0).coerceAtLeast(0.0)
        val maxX = ceil(allPoints.maxOf { it.moistureContent } + 2.0)
        val minY = floor((allPoints.minOf { it.dryDensity } - 0.05) * 20) / 20.0
        val maxY = ceil((allPoints.maxOf { it.dryDensity } + 0.05) * 20) / 20.0
        
        val xRange = maxX - minX
        val yRange = maxY - minY
        
        // Draw Grid and Labels
        // X-Axis (Moisture)
        val xStep = 1.0
        var cx = minX
        while (cx <= maxX + 0.001) {
            val xPos = graphLeft + ((cx - minX) / xRange * graphWidth).toFloat()
            canvas.drawLine(xPos, graphTop, xPos, graphBottom, paintGridMajor)
            paintTextSmall.textAlign = Paint.Align.CENTER
            canvas.drawText(cx.toInt().toString(), xPos, graphBottom + 12f, paintTextSmall)
            cx += xStep
        }
        
        // Y-Axis (Density)
        val yStep = 0.05
        var cy = minY
        while (cy <= maxY + 0.001) {
            val yPos = graphBottom - ((cy - minY) / yRange * graphHeight).toFloat()
            canvas.drawLine(graphLeft, yPos, graphRight, yPos, paintGridMajor)
            paintTextSmall.textAlign = Paint.Align.RIGHT
            canvas.drawText(String.format("%.2f", cy), graphLeft - 5f, yPos + 3f, paintTextSmall)
            cy += yStep
        }
        
        // Axis Titles
        paintTextNormal.textAlign = Paint.Align.CENTER
        canvas.drawText("Moisture Content (%)", graphLeft + graphWidth/2, graphBottom + 28f, paintTextNormal)

        canvas.save()
        canvas.rotate(-90f, graphLeft - 35f, graphTop + graphHeight/2)
        canvas.drawText("Dry Density (g/cm³)", graphLeft - 35f, graphTop + graphHeight/2, paintTextNormal)
        canvas.restore()

        // Draw Fitted Curve
        if (fittedPoints.isNotEmpty()) {
            val path = Path()
            var first = true
            fittedPoints.sortedBy { it.mc }.forEach { p ->
                 val x = graphLeft + ((p.mc - minX) / xRange * graphWidth).toFloat()
                 val y = graphBottom - ((p.dd - minY) / yRange * graphHeight).toFloat()
                 if (x in graphLeft..graphRight && y in graphTop..graphBottom) {
                     if (first) { path.moveTo(x, y); first = false } else { path.lineTo(x, y) }
                 }
            }
            canvas.drawPath(path, paintCurve)
        }
        
        // Draw ZAV Curve
        if (zavPoints.isNotEmpty()) {
            val path = Path()
            var first = true
            zavPoints.sortedBy { it.mc }.forEach { p ->
                 val x = graphLeft + ((p.mc - minX) / xRange * graphWidth).toFloat()
                 val y = graphBottom - ((p.dd - minY) / yRange * graphHeight).toFloat()
                 if (x in graphLeft..graphRight && y in graphTop..graphBottom) {
                     if (first) { path.moveTo(x, y); first = false } else { path.lineTo(x, y) }
                 }
            }
            canvas.drawPath(path, paintZavCurve)
        }

        // Draw Measured Points
        points.forEach { p ->
             val x = graphLeft + ((p.moistureContent - minX) / xRange * graphWidth).toFloat()
             val y = graphBottom - ((p.dryDensity - minY) / yRange * graphHeight).toFloat()
             if (x in graphLeft..graphRight && y in graphTop..graphBottom) {
                 canvas.drawCircle(x, y, 3.5f, paintPoint)
             }
        }
    }

    private fun drawDataTable(canvas: Canvas, startY: Float, width: Float, report: ProctorReport) {
        var y = startY
        val margin = 40f
        val startX = margin

        val colWidths = floatArrayOf(0.15f, 0.25f, 0.2f, 0.2f, 0.2f)
        val colX = FloatArray(colWidths.size + 1)
        colX[0] = startX
        for (i in colWidths.indices) {
            colX[i + 1] = colX[i] + (width * colWidths[i])
        }

        val headerLabels = listOf("Pt. No", "Wet Mass+Mold(g)", "Moisture (%)", "Wet Dens.(g/cm³)", "Dry Dens.(g/cm³)")

        // Header
        val headerRect = RectF(startX, y, startX + width, y + TABLE_HEADER_HEIGHT)
        val paintHeaderBg = Paint().apply { color = Color.parseColor("#E0E0E0"); style = Paint.Style.FILL }
        canvas.drawRect(headerRect, paintHeaderBg)
        canvas.drawRect(headerRect, paintLine)

        paintTextBold.textAlign = Paint.Align.CENTER
        for (i in headerLabels.indices) {
            val cellX = colX[i] + (colX[i + 1] - colX[i]) / 2
            canvas.drawText(headerLabels[i], cellX, y + 16f, paintTextBold)
            if (i > 0) canvas.drawLine(colX[i], y, colX[i], y + TABLE_HEADER_HEIGHT, paintLine)
        }
        y += TABLE_HEADER_HEIGHT
        
        val points = report.result?.points ?: emptyList()
        val moldWeight = report.parameters.moldWeight.toDoubleOrNull() ?: 0.0
        val moldVolume = report.parameters.moldVolume.toDoubleOrNull() ?: 0.0

        paintTextNormal.textAlign = Paint.Align.CENTER
        points.forEachIndexed { index, point ->
            val rowRect = RectF(startX, y, startX + width, y + TABLE_ROW_HEIGHT)
            if (index % 2 == 1) canvas.drawRect(rowRect, paintTableFillOdd)

            val totalWeight = if(moldVolume > 0) (point.wetDensity * moldVolume) + moldWeight else 0.0
            
            drawCellText(canvas, (index + 1).toString(), colX[0], colX[1], y)
            drawCellText(canvas, String.format(Locale.US, "%.1f", totalWeight), colX[1], colX[2], y)
            drawCellText(canvas, String.format(Locale.US, "%.1f", point.moistureContent), colX[2], colX[3], y)
            drawCellText(canvas, String.format(Locale.US, "%.3f", point.wetDensity), colX[3], colX[4], y)
            drawCellText(canvas, String.format(Locale.US, "%.3f", point.dryDensity), colX[4], colX[5], y)

            for (i in 1 until colX.size) {
                canvas.drawLine(colX[i], y, colX[i], y + TABLE_ROW_HEIGHT, paintLine)
            }
            canvas.drawRect(rowRect, paintLine)
            y += TABLE_ROW_HEIGHT
        }
    }
    
    private fun drawCellText(canvas: Canvas, text: String, xStart: Float, xEnd: Float, yStart: Float) {
        val x = xStart + (xEnd - xStart) / 2
        val y = yStart + 13f
        canvas.drawText(text, x, y, paintTextNormal)
    }
}
