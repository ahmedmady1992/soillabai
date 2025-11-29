package com.example.soillab.reports.engine.renderers

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import com.example.soillab.fwd.FwdReport
import java.util.Locale

class FwdReportRenderer {

    // --- Configuration ---
    private val TABLE_HEADER_HEIGHT = 28f
    private val TABLE_ROW_HEIGHT = 22f
    private val SUMMARY_BOX_HEIGHT = 120f
    private val GRAPH_HEIGHT = 250f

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

    private val paintPoint = Paint().apply {
        color = Color.RED
        style = Paint.Style.FILL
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

    fun render(canvas: Canvas, top: Float, contentWidth: Float, report: FwdReport) {
        var currentY = top

        // 1. Summary Box
        drawSummaryBox(canvas, currentY, contentWidth, report)
        currentY += SUMMARY_BOX_HEIGHT + 25f

        // 2. Deflection Basin Chart
        drawBasinChart(canvas, currentY, contentWidth, report)
        currentY += GRAPH_HEIGHT + 25f

        // 3. Readings Table
        drawReadingsTable(canvas, currentY, contentWidth, report)
    }

    private fun drawSummaryBox(canvas: Canvas, y: Float, width: Float, report: FwdReport) {
        val result = report.result
        val rect = RectF(40f, y, 40f + width, y + SUMMARY_BOX_HEIGHT)
        
        canvas.drawRect(rect, paintBoxBg)
        canvas.drawRect(rect, paintLine)

        var currentY = y + 25f
        val leftMargin = 55f
        
        paintTextTitle.textAlign = Paint.Align.LEFT
        canvas.drawText("TEST PARAMETERS & RESULTS", leftMargin, currentY, paintTextTitle)
        currentY += 25f

        val col1 = leftMargin
        val col2 = leftMargin + width * 0.5f

        paintTextBold.textAlign = Paint.Align.LEFT
        paintTextNormal.textAlign = Paint.Align.LEFT

        // Parameters
        canvas.drawText("Plate Radius:", col1, currentY, paintTextBold)
        canvas.drawText("${report.data.plateRadius} mm", col1 + 100f, currentY, paintTextNormal)

        canvas.drawText("Applied Load:", col2, currentY, paintTextBold)
        canvas.drawText("${report.data.appliedLoad} kN", col2 + 120f, currentY, paintTextNormal)

        currentY += 25f
        
        // Results
        if (result != null) {
            canvas.drawText("Elastic Modulus (E):", col1, currentY, paintTextBold)
            val eVal = String.format(Locale.US, "%.0f MPa", result.elasticModulus)
            canvas.drawText(eVal, col1 + 130f, currentY, paintTextNormal)
            
            if (result.subgradeModulus > 0) {
                canvas.drawText("Subgrade Modulus (k):", col2, currentY, paintTextBold)
                val kVal = String.format(Locale.US, "%.1f MPa/m", result.subgradeModulus)
                canvas.drawText(kVal, col2 + 150f, currentY, paintTextNormal)
            }
        }
    }

    private fun drawBasinChart(canvas: Canvas, topY: Float, width: Float, report: FwdReport) {
        val margin = 40f
        val graphLeft = margin + 45f
        val graphRight = margin + width - 10f
        val graphBottom = topY + GRAPH_HEIGHT
        val graphTop = topY + 25f
        val graphWidth = graphRight - graphLeft
        val graphHeight = graphBottom - graphTop

        paintTextTitle.textAlign = Paint.Align.CENTER
        canvas.drawText("DEFLECTION BASIN", margin + width / 2, topY + 12f, paintTextTitle)

        // Frame
        val graphRect = RectF(graphLeft, graphTop, graphRight, graphBottom)
        canvas.drawRect(graphRect, paintLine)

        val readings = report.readings.sortedBy { it.offsetMm.toDoubleOrNull() ?: 0.0 }
        if (readings.isEmpty()) return

        // Axis Bounds
        val maxOffset = readings.last().offsetMm.toDoubleOrNull() ?: 0.0
        val maxDeflection = readings.maxOfOrNull { it.deflectionMicrons.toDoubleOrNull() ?: 0.0 } ?: 0.0
        
        val xMax = (kotlin.math.ceil(maxOffset / 100.0) * 100.0).coerceAtLeast(100.0)
        val yMax = (kotlin.math.ceil(maxDeflection / 100.0) * 100.0).coerceAtLeast(100.0)

        // X-Axis (Offset)
        val xStep = xMax / 5.0
        for (i in 0..5) {
            val value = i * xStep
            val xPos = graphLeft + (value / xMax * graphWidth).toFloat()
            canvas.drawLine(xPos, graphTop, xPos, graphBottom, paintGridMajor)
            paintTextSmall.textAlign = Paint.Align.CENTER
            canvas.drawText(value.toInt().toString(), xPos, graphBottom + 15f, paintTextSmall)
        }

        // Y-Axis (Deflection - Inverted?) Usually basins are plotted downwards, but standard charts plot magnitude up.
        // Let's plot magnitude upwards for clarity unless specified.
        val yStep = yMax / 5.0
        for (i in 0..5) {
            val value = i * yStep
            val yPos = graphBottom - (value / yMax * graphHeight).toFloat()
            canvas.drawLine(graphLeft, yPos, graphRight, yPos, paintGridMajor)
            paintTextSmall.textAlign = Paint.Align.RIGHT
            canvas.drawText(value.toInt().toString(), graphLeft - 5f, yPos + 3f, paintTextSmall)
        }

        // Labels
        paintTextNormal.textAlign = Paint.Align.CENTER
        canvas.drawText("Sensor Offset (mm)", graphLeft + graphWidth/2, graphBottom + 30f, paintTextNormal)
        
        canvas.save()
        canvas.rotate(-90f, graphLeft - 35f, graphTop + graphHeight/2)
        canvas.drawText("Deflection (microns)", graphLeft - 35f, graphTop + graphHeight/2, paintTextNormal)
        canvas.restore()

        // Plot
        val path = Path()
        var first = true
        
        readings.forEach { r ->
            val xVal = r.offsetMm.toDoubleOrNull() ?: 0.0
            val yVal = r.deflectionMicrons.toDoubleOrNull() ?: 0.0
            
            val x = graphLeft + (xVal / xMax * graphWidth).toFloat()
            val y = graphBottom - (yVal / yMax * graphHeight).toFloat()
            
            if (first) { path.moveTo(x, y); first = false } else { path.lineTo(x, y) }
            canvas.drawCircle(x, y, 4f, paintPoint)
        }
        canvas.drawPath(path, paintCurve)
    }

    private fun drawReadingsTable(canvas: Canvas, topY: Float, width: Float, report: FwdReport) {
        var currentY = topY
        val margin = 40f
        
        paintTextTitle.textAlign = Paint.Align.LEFT
        canvas.drawText("SENSOR READINGS", margin, currentY, paintTextTitle)
        currentY += 20f

        val headerHeight = TABLE_HEADER_HEIGHT
        val rowHeight = TABLE_ROW_HEIGHT
        val colWidth = width / 2
        val startX = margin
        
        // Header
        val headerRect = RectF(startX, currentY, startX + width, currentY + headerHeight)
        canvas.drawRect(headerRect, Paint().apply { color = Color.parseColor("#E0E0E0"); style = Paint.Style.FILL })
        canvas.drawRect(headerRect, paintLine)
        
        paintTextBold.textAlign = Paint.Align.CENTER
        canvas.drawText("Offset (mm)", startX + colWidth/2, currentY + 18f, paintTextBold)
        canvas.drawText("Deflection (microns)", startX + 1.5f*colWidth, currentY + 18f, paintTextBold)
        canvas.drawLine(startX + colWidth, currentY, startX + colWidth, currentY + headerHeight, paintLine)
        
        currentY += headerHeight
        
        paintTextNormal.textAlign = Paint.Align.CENTER
        report.readings.sortedBy { it.offsetMm.toDoubleOrNull() ?: 0.0 }.forEachIndexed { i, r ->
            val rowRect = RectF(startX, currentY, startX + width, currentY + rowHeight)
            if (i % 2 == 1) canvas.drawRect(rowRect, paintTableFillOdd)
            canvas.drawRect(rowRect, paintLine)
            
            canvas.drawText(r.offsetMm, startX + colWidth/2, currentY + 14f, paintTextNormal)
            canvas.drawText(r.deflectionMicrons, startX + 1.5f*colWidth, currentY + 14f, paintTextNormal)
            canvas.drawLine(startX + colWidth, currentY, startX + colWidth, currentY + rowHeight, paintLine)
            
            currentY += rowHeight
        }
    }
}
