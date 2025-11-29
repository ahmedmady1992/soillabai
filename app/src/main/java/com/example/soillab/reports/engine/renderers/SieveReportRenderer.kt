package com.example.soillab.reports.engine.renderers

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import com.example.soillab.data.ReportSummary
import com.example.soillab.sieveanalysis.Sieve
import com.example.soillab.sieveanalysis.SieveAnalysisReport
import kotlin.math.log10

/**
 * SieveReportRenderer
 * Improved layout to prevent overlapping and provide a more professional look.
 * Renders content across two pages.
 */
class SieveReportRenderer {

    // --- Configuration ---
    private val TABLE_HEADER_HEIGHT = 28f
    private val TABLE_ROW_HEIGHT = 22f
    private val GRAPH_HEIGHT = 280f // Slightly reduced to fit more content
    private val GRAPH_MARGIN_TOP = 25f
    private val SUMMARY_BOX_HEIGHT = 120f // Increased height for better layout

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
        color = Color.BLUE // Use a distinct color for the curve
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

    /**
     * Renders the first page of the report, which contains the results table.
     */
    fun renderPageOne(canvas: Canvas, startY: Float, width: Float, reportData: SieveAnalysisReport) {
        val sievesToRender = reportData.result?.sieves ?: reportData.sieves
        drawResultsTable(canvas, startY, width, sievesToRender)
    }

    /**
     * Renders the second page of the report, containing the gradation curve and summary.
     */
    fun renderPageTwo(canvas: Canvas, startY: Float, width: Float, reportData: SieveAnalysisReport) {
        var currentY = startY

        // 1. Gradation Curve
        drawGradationCurve(canvas, currentY, width, reportData.result?.sieves ?: reportData.sieves)

        // 2. Classification Summary
        currentY += GRAPH_HEIGHT + 60f // Position summary box below the graph area
        drawClassificationSummaryBox(canvas, currentY, width, reportData)
    }

    private fun drawResultsTable(canvas: Canvas, startY: Float, width: Float, data: List<Sieve>): Float {
        var y = startY
        val margin = 40f
        val tableWidth = width
        val startX = margin

        // Adjusted column widths for better spacing
        val colWidths = floatArrayOf(0.12f, 0.12f, 0.18f, 0.18f, 0.18f, 0.22f)
        val colX = FloatArray(colWidths.size + 1)
        colX[0] = startX
        for (i in colWidths.indices) {
            colX[i + 1] = colX[i] + (tableWidth * colWidths[i])
        }

        val headerLabels = arrayOf("Sieve (mm)", "Size (in)", "Retained (g)", "% Retained", "% Passing", "Specifications")

        // Draw Header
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

        // Draw Rows
        paintTextNormal.textAlign = Paint.Align.CENTER
        data.forEachIndexed { index, sieve ->
            val rowRect = RectF(startX, y, startX + tableWidth, y + TABLE_ROW_HEIGHT)
            if (index % 2 == 1) canvas.drawRect(rowRect, paintTableFillOdd)

            drawCellText(canvas, String.format("%.2f", sieve.sizeMm), colX[0], colX[1], y)
            drawCellText(canvas, getSieveName(sieve.sizeMm), colX[1], colX[2], y)
            drawCellText(canvas, String.format("%.1f", sieve.getRetainedDouble()), colX[2], colX[3], y)
            drawCellText(canvas, String.format("%.1f", sieve.percentRetained), colX[3], colX[4], y)

            // Highlight Percent Passing
            val oldTypeface = paintTextNormal.typeface
            paintTextNormal.typeface = Typeface.DEFAULT_BOLD
            drawCellText(canvas, String.format("%.1f", sieve.percentPassing), colX[4], colX[5], y)
            paintTextNormal.typeface = oldTypeface

            drawCellText(canvas, "-", colX[5], colX[6], y) // Spec placeholder

            // Vertical lines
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

    private fun drawGradationCurve(canvas: Canvas, topY: Float, width: Float, data: List<Sieve>) {
        val margin = 40f
        val graphLeft = margin + 35f
        val graphRight = margin + width - 10f
        val graphBottom = topY + GRAPH_HEIGHT
        val graphTop = topY + 25f

        paintTextTitle.textAlign = Paint.Align.CENTER
        canvas.drawText("PARTICLE SIZE DISTRIBUTION CURVE", margin + width / 2, topY + 12f, paintTextTitle)

        val graphRect = RectF(graphLeft, graphTop, graphRight, graphBottom)
        canvas.drawRect(graphRect, paintLine)

        val xMin = 0.01
        val xMax = 100.0
        val logMax = log10(xMax)
        val logMin = log10(xMin)
        val logRange = logMax - logMin
        val graphWidth = graphRight - graphLeft

        // X-Axis (Logarithmic)
        var currentVal = xMin
        while (currentVal <= xMax * 1.01) {
            val xPos = getXPos(currentVal, graphLeft, graphWidth, logMax, logRange)
            canvas.drawLine(xPos, graphTop, xPos, graphBottom, paintGridMajor)
            
            val label = if (currentVal >= 1) currentVal.toInt().toString() else currentVal.toString()
            canvas.drawText(label, xPos, graphBottom + 12f, paintTextSmall)
            currentVal *= 10.0
        }

        // Minor grid lines for log scale
        currentVal = xMin
        for (cycle in 0..3) {
            val base = currentVal
            for (i in 2..9) {
                val value = base * i
                if (value > xMax) break
                val xPos = getXPos(value, graphLeft, graphWidth, logMax, logRange)
                canvas.drawLine(xPos, graphTop, xPos, graphBottom, paintGridMinor)
            }
            currentVal *= 10.0
        }

        // Y-Axis (Linear)
        val graphHeight = graphBottom - graphTop
        for (i in 0..10) {
            val value = i * 10
            val yPos = graphBottom - (value.toFloat() / 100f * graphHeight)
            canvas.drawLine(graphLeft, yPos, graphRight, yPos, paintGridMajor)
            
            paintTextSmall.textAlign = Paint.Align.RIGHT
            canvas.drawText(value.toString(), graphLeft - 5f, yPos + 3f, paintTextSmall)
        }

        paintTextNormal.textAlign = Paint.Align.CENTER
        canvas.drawText("Particle Size (mm)", graphLeft + graphWidth/2, graphBottom + 28f, paintTextNormal)

        canvas.save()
        canvas.rotate(-90f, graphLeft - 28f, graphTop + graphHeight/2)
        canvas.drawText("Percent Passing (%)", graphLeft - 28f, graphTop + graphHeight/2, paintTextNormal)
        canvas.restore()

        // Plot the Curve
        if (data.isEmpty()) return
        val path = Path()
        var firstPoint = true
        val sortedData = data.filter { it.sizeMm > 0 }.sortedByDescending { it.sizeMm }

        for (sieve in sortedData) {
            if (sieve.sizeMm > xMax || sieve.sizeMm < xMin) continue

            val x = getXPos(sieve.sizeMm, graphLeft, graphWidth, logMax, logRange)
            val y = graphBottom - (sieve.percentPassing.toFloat() / 100f * graphHeight)

            if (firstPoint) {
                path.moveTo(x, y)
                firstPoint = false
            } else {
                path.lineTo(x, y)
            }
            canvas.drawCircle(x, y, 3f, paintPoint)
        }
        canvas.drawPath(path, paintCurve)
    }

    private fun drawClassificationSummaryBox(canvas: Canvas, y: Float, width: Float, report: SieveAnalysisReport) {
        val result = report.result ?: return
        val margin = 40f
        val boxWidth = width
        
        // Draw Background Box
        val boxRect = RectF(margin, y, margin + boxWidth, y + SUMMARY_BOX_HEIGHT)
        canvas.drawRect(boxRect, paintBoxBg)
        canvas.drawRect(boxRect, paintLine)

        var currentY = y + 18f
        paintTextTitle.textAlign = Paint.Align.LEFT
        canvas.drawText("SUMMARY & CLASSIFICATION", margin + 10f, currentY, paintTextTitle)
        
        currentY += 22f
        val col1 = margin + 15f
        val col2 = margin + boxWidth * 0.33f
        val col3 = margin + boxWidth * 0.66f

        // D-Values
        paintTextNormal.textAlign = Paint.Align.LEFT
        canvas.drawText("D10: ${formatD(result.d10)} mm", col1, currentY, paintTextNormal)
        canvas.drawText("D30: ${formatD(result.d30)} mm", col2, currentY, paintTextNormal)
        canvas.drawText("D60: ${formatD(result.d60)} mm", col3, currentY, paintTextNormal)

        currentY += 18f
        canvas.drawText("Cu: ${formatD(result.cu)}", col1, currentY, paintTextNormal)
        canvas.drawText("Cc: ${formatD(result.cc)}", col2, currentY, paintTextNormal)

        currentY += 22f
        // Fractions
        canvas.drawText("Gravel: ${String.format("%.1f", result.percentGravel)}%", col1, currentY, paintTextNormal)
        canvas.drawText("Sand: ${String.format("%.1f", result.percentSand)}%", col2, currentY, paintTextNormal)
        canvas.drawText("Fines: ${String.format("%.1f", result.percentFines)}%", col3, currentY, paintTextNormal)

        // Classifications
        if (result.classification != null) {
            currentY += 22f
            val uscs = result.classification.uscs
            val aashto = result.classification.aashto
            
            canvas.drawText("USCS: ", col1, currentY, paintTextBold)
            canvas.drawText("${uscs.groupSymbol} (${uscs.groupNameFallback})", col1 + 40f, currentY, paintTextNormal)
            
            canvas.drawText("AASHTO: ", col3 - 20f, currentY, paintTextBold)
            canvas.drawText("${aashto.groupName} (${aashto.groupIndex})", col3 + 35f, currentY, paintTextNormal)
        }
    }

    private fun formatD(valDouble: Double?): String {
        return if (valDouble != null) String.format("%.3f", valDouble) else "-"
    }

    private fun getXPos(value: Double, left: Float, width: Float, logMax: Double, logRange: Double): Float {
        val logVal = log10(value.coerceAtLeast(0.0001))
        val ratio = (logMax - logVal) / logRange
        return (left + (ratio * width)).toFloat()
    }

    private fun getSieveName(mm: Double): String {
        return when {
            mm >= 75.0 -> "3\""
            mm >= 50.0 -> "2\""
            mm >= 37.5 -> "1.5\""
            mm >= 25.0 -> "1\""
            mm >= 19.0 -> "3/4\""
            mm >= 12.5 -> "1/2\""
            mm >= 9.5 -> "3/8\""
            mm >= 4.75 -> "#4"
            mm >= 2.00 -> "#10"
            mm >= 0.850 -> "#20"
            mm >= 0.425 -> "#40"
            mm >= 0.250 -> "#60"
            mm >= 0.150 -> "#100"
            mm >= 0.075 -> "#200"
            mm == 0.0 -> "Pan"
            else -> String.format("%.3f", mm)
        }
    }
}
