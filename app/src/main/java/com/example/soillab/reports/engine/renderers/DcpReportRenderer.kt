package com.example.soillab.reports.engine.renderers

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import com.example.soillab.dcp.DcpReadingPoint
import com.example.soillab.dcp.DcpResult
import java.util.Locale

class DcpReportRenderer {

    // --- Configuration ---
    private val TABLE_HEADER_HEIGHT = 28f
    private val TABLE_ROW_HEIGHT = 20f
    private val SUMMARY_BOX_HEIGHT = 100f
    private val GRAPH_HEIGHT = 300f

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

    private val paintBoxBg = Paint().apply {
        color = Color.parseColor("#F0F4F8")
        style = Paint.Style.FILL
    }

    private val paintTableFillOdd = Paint().apply {
        color = Color.parseColor("#F9F9F9")
        style = Paint.Style.FILL
    }

    fun render(canvas: Canvas, startY: Float, width: Float, readings: List<DcpReadingPoint>, result: DcpResult) {
        var currentY = startY

        // 1. Summary Box
        drawSummaryBox(canvas, currentY, width, result)
        currentY += SUMMARY_BOX_HEIGHT + 25f

        // 2. Chart (DCP Profile)
        drawDcpProfileChart(canvas, currentY, width, readings)
        currentY += GRAPH_HEIGHT + 25f

        // 3. Tables (Side by Side: Readings & Layers)
        drawTables(canvas, currentY, width, readings, result)
    }

    private fun drawSummaryBox(canvas: Canvas, y: Float, width: Float, result: DcpResult) {
        val rect = RectF(40f, y, 40f + width, y + SUMMARY_BOX_HEIGHT)
        canvas.drawRect(rect, paintBoxBg)
        canvas.drawRect(rect, paintLine)

        var currentY = y + 25f
        val leftMargin = 55f
        
        paintTextTitle.textAlign = Paint.Align.LEFT
        canvas.drawText("TEST SUMMARY (ASTM D6951)", leftMargin, currentY, paintTextTitle)
        currentY += 25f

        val col1 = leftMargin
        val col2 = leftMargin + width * 0.5f

        paintTextBold.textAlign = Paint.Align.LEFT
        paintTextNormal.textAlign = Paint.Align.LEFT

        // Total Depth
        canvas.drawText("Total Penetration Depth:", col1, currentY, paintTextBold)
        canvas.drawText("${String.format(Locale.US, "%.0f", result.totalDepth)} mm", col1 + 150f, currentY, paintTextNormal)

        // Number of Layers
        canvas.drawText("Identified Layers:", col2, currentY, paintTextBold)
        canvas.drawText("${result.layers.size}", col2 + 150f, currentY, paintTextNormal)

        currentY += 25f
        
        // Weighted Avg CBR (Simple calc for display)
        val weightedCbr = if (result.totalDepth > 0) {
            result.layers.sumOf { (it.depthEnd - it.depthStart) * it.estimatedCbr } / result.totalDepth
        } else 0.0
        
        canvas.drawText("Weighted Avg. CBR:", col1, currentY, paintTextBold)
        canvas.drawText("${String.format(Locale.US, "%.1f", weightedCbr)} %", col1 + 150f, currentY, paintTextNormal)
    }

    private fun drawDcpProfileChart(canvas: Canvas, topY: Float, width: Float, readings: List<DcpReadingPoint>) {
        val margin = 40f
        val graphLeft = margin + 45f
        val graphRight = margin + width - 10f
        val graphBottom = topY + GRAPH_HEIGHT
        val graphTop = topY + 25f
        val graphWidth = graphRight - graphLeft
        val graphHeight = graphBottom - graphTop

        paintTextTitle.textAlign = Paint.Align.CENTER
        canvas.drawText("DCP PENETRATION PROFILE", margin + width / 2, topY + 12f, paintTextTitle)

        // Frame
        val graphRect = RectF(graphLeft, graphTop, graphRight, graphBottom)
        canvas.drawRect(graphRect, paintLine)

        if (readings.isEmpty()) return

        // Data Prep
        val maxBlows = readings.maxOfOrNull { it.cumulativeBlows.toDoubleOrNull() ?: 0.0 } ?: 10.0
        val maxDepth = readings.maxOfOrNull { it.cumulativePenetration.toDoubleOrNull() ?: 0.0 } ?: 100.0
        
        // Round max values for axes
        val axisMaxBlows = (kotlin.math.ceil(maxBlows / 10.0) * 10.0).coerceAtLeast(10.0)
        val axisMaxDepth = (kotlin.math.ceil(maxDepth / 100.0) * 100.0).coerceAtLeast(100.0)

        // X-Axis (Blows)
        val xStep = axisMaxBlows / 5.0
        for (i in 0..5) {
            val value = i * xStep
            val xPos = graphLeft + (value / axisMaxBlows * graphWidth).toFloat()
            canvas.drawLine(xPos, graphTop, xPos, graphBottom, paintGridMajor)
            paintTextNormal.textAlign = Paint.Align.CENTER
            canvas.drawText(value.toInt().toString(), xPos, graphBottom + 15f, paintTextNormal)
        }

        // Y-Axis (Depth - Reversed, 0 at top)
        val yStep = axisMaxDepth / 5.0
        for (i in 0..5) {
            val value = i * yStep
            val yPos = graphTop + (value / axisMaxDepth * graphHeight).toFloat()
            canvas.drawLine(graphLeft, yPos, graphRight, yPos, paintGridMajor)
            paintTextNormal.textAlign = Paint.Align.RIGHT
            canvas.drawText(value.toInt().toString(), graphLeft - 5f, yPos + 3f, paintTextNormal)
        }

        // Labels
        paintTextNormal.textAlign = Paint.Align.CENTER
        canvas.drawText("Cumulative Blows", graphLeft + graphWidth/2, graphBottom + 30f, paintTextNormal)
        
        canvas.save()
        canvas.rotate(-90f, graphLeft - 35f, graphTop + graphHeight/2)
        canvas.drawText("Depth (mm)", graphLeft - 35f, graphTop + graphHeight/2, paintTextNormal)
        canvas.restore()

        // Plot
        val path = Path()
        path.moveTo(graphLeft, graphTop) // Start at 0,0
        
        readings.forEach { p ->
            val blows = p.cumulativeBlows.toDoubleOrNull() ?: 0.0
            val depth = p.cumulativePenetration.toDoubleOrNull() ?: 0.0
            
            val x = graphLeft + (blows / axisMaxBlows * graphWidth).toFloat()
            val y = graphTop + (depth / axisMaxDepth * graphHeight).toFloat()
            path.lineTo(x, y)
        }
        canvas.drawPath(path, paintCurve)
    }

    private fun drawTables(canvas: Canvas, y: Float, width: Float, readings: List<DcpReadingPoint>, result: DcpResult) {
        val margin = 40f
        val gap = 20f
        val tableWidth = (width - gap) / 2
        
        // Left Table: Layer Analysis
        drawLayerTable(canvas, y, margin, tableWidth, result.layers)
        
        // Right Table: Raw Readings (First 20 or so to fit page)
        drawReadingsTable(canvas, y, margin + tableWidth + gap, tableWidth, readings)
    }

    private fun drawLayerTable(canvas: Canvas, topY: Float, startX: Float, width: Float, layers: List<com.example.soillab.dcp.DcpLayerResult>) {
        var currentY = topY
        paintTextBold.textAlign = Paint.Align.LEFT
        canvas.drawText("LAYER ANALYSIS", startX, currentY, paintTextBold)
        currentY += 15f

        val headerHeight = TABLE_HEADER_HEIGHT
        val rowHeight = TABLE_ROW_HEIGHT
        val colWidth = width / 3
        
        // Header
        val headerRect = RectF(startX, currentY, startX + width, currentY + headerHeight)
        canvas.drawRect(headerRect, Paint().apply { color = Color.parseColor("#E0E0E0"); style = Paint.Style.FILL })
        canvas.drawRect(headerRect, paintLine)
        
        paintTextBold.textAlign = Paint.Align.CENTER
        canvas.drawText("Depth (mm)", startX + colWidth/2, currentY + 18f, paintTextBold)
        canvas.drawText("DCP Index", startX + 1.5f*colWidth, currentY + 18f, paintTextBold)
        canvas.drawText("CBR %", startX + 2.5f*colWidth, currentY + 18f, paintTextBold)
        
        currentY += headerHeight
        
        paintTextNormal.textAlign = Paint.Align.CENTER
        layers.forEachIndexed { i, layer ->
            val rowRect = RectF(startX, currentY, startX + width, currentY + rowHeight)
            if (i % 2 == 1) canvas.drawRect(rowRect, paintTableFillOdd)
            canvas.drawRect(rowRect, paintLine)
            
            val depthStr = "${layer.depthStart.toInt()}-${layer.depthEnd.toInt()}"
            canvas.drawText(depthStr, startX + colWidth/2, currentY + 14f, paintTextNormal)
            canvas.drawText(String.format(Locale.US, "%.1f", layer.avgDcpIndex), startX + 1.5f*colWidth, currentY + 14f, paintTextNormal)
            canvas.drawText(String.format(Locale.US, "%.1f", layer.estimatedCbr), startX + 2.5f*colWidth, currentY + 14f, paintTextNormal)
            
            currentY += rowHeight
        }
    }

    private fun drawReadingsTable(canvas: Canvas, topY: Float, startX: Float, width: Float, readings: List<DcpReadingPoint>) {
        var currentY = topY
        paintTextBold.textAlign = Paint.Align.LEFT
        canvas.drawText("FIELD DATA (Partial)", startX, currentY, paintTextBold)
        currentY += 15f

        val headerHeight = TABLE_HEADER_HEIGHT
        val rowHeight = TABLE_ROW_HEIGHT
        val colWidth = width / 2
        
        // Header
        val headerRect = RectF(startX, currentY, startX + width, currentY + headerHeight)
        canvas.drawRect(headerRect, Paint().apply { color = Color.parseColor("#E0E0E0"); style = Paint.Style.FILL })
        canvas.drawRect(headerRect, paintLine)
        
        paintTextBold.textAlign = Paint.Align.CENTER
        canvas.drawText("Blows", startX + colWidth/2, currentY + 18f, paintTextBold)
        canvas.drawText("Depth (mm)", startX + 1.5f*colWidth, currentY + 18f, paintTextBold)
        
        currentY += headerHeight
        
        paintTextNormal.textAlign = Paint.Align.CENTER
        // Limit to ~15 rows to fit on page
        readings.take(15).forEachIndexed { i, r ->
            val rowRect = RectF(startX, currentY, startX + width, currentY + rowHeight)
            if (i % 2 == 1) canvas.drawRect(rowRect, paintTableFillOdd)
            canvas.drawRect(rowRect, paintLine)
            
            canvas.drawText(r.cumulativeBlows, startX + colWidth/2, currentY + 14f, paintTextNormal)
            canvas.drawText(r.cumulativePenetration, startX + 1.5f*colWidth, currentY + 14f, paintTextNormal)
            
            currentY += rowHeight
        }
        if (readings.size > 15) {
             currentY += 5
             paintTextNormal.textAlign = Paint.Align.CENTER
             canvas.drawText("... ${readings.size - 15} more readings ...", startX + width/2, currentY + 10f, paintTextNormal)
        }
    }
}
