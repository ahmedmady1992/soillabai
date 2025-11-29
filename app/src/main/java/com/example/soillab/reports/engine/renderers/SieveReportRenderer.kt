package com.example.soillab.reports.engine.renderers

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import com.example.soillab.sieveanalysis.Sieve
import com.example.soillab.sieveanalysis.SieveAnalysisReport
import com.example.soillab.sieveanalysis.SampleType
import com.example.soillab.sieveanalysis.SieveSpecification
import kotlin.math.abs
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
    private val GRAPH_HEIGHT = 280f
    private val SUMMARY_BOX_HEIGHT = 220f // Increased height to accommodate separated classifications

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

    fun renderPageOne(canvas: Canvas, startY: Float, width: Float, reportData: SieveAnalysisReport, spec: SieveSpecification?) {
        var currentY = startY
        val margin = 40f

        // --- Draw Sample Weight & Type (Moved from Summary Box) ---
        paintTextBold.textAlign = Paint.Align.LEFT
        canvas.drawText("Total Sample Weight: ${reportData.parameters.initialWeight} g", margin, currentY + 10f, paintTextBold)

        val typeStr = if (reportData.parameters.sampleType == SampleType.SOIL) "Soil" else "Aggregate"
        paintTextNormal.textAlign = Paint.Align.RIGHT
        canvas.drawText("Sample Type: $typeStr", margin + width, currentY + 10f, paintTextNormal)

        currentY += 25f

        val sievesToRender = reportData.result?.sieves ?: reportData.sieves
        drawResultsTable(canvas, currentY, width, sievesToRender, spec)
    }

    fun renderPageTwo(canvas: Canvas, startY: Float, width: Float, reportData: SieveAnalysisReport) {
        var currentY = startY
        drawGradationCurve(canvas, currentY, width, reportData.result?.sieves ?: reportData.sieves)
        currentY += GRAPH_HEIGHT + 50f
        drawClassificationSummaryBox(canvas, currentY, width, reportData)
    }

    private fun drawResultsTable(canvas: Canvas, startY: Float, width: Float, data: List<Sieve>, spec: SieveSpecification?): Float {
        var y = startY
        val margin = 40f
        val tableWidth = width
        val startX = margin

        val colWidths = floatArrayOf(0.14f, 0.14f, 0.16f, 0.16f, 0.16f, 0.24f)
        val colX = FloatArray(colWidths.size + 1)
        colX[0] = startX
        for (i in colWidths.indices) {
            colX[i + 1] = colX[i] + (tableWidth * colWidths[i])
        }

        val headerLabels = arrayOf("Sieve (mm)", "Designation", "Retained (g)", "% Retained", "% Passing", "Specifications")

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
        data.forEachIndexed { index, sieve ->
            val rowRect = RectF(startX, y, startX + tableWidth, y + TABLE_ROW_HEIGHT)
            if (index % 2 == 1) canvas.drawRect(rowRect, paintTableFillOdd)

            val sizeStr = if (sieve.name == "Pan") "-" else String.format("%.2f", sieve.sizeMm)
            drawCellText(canvas, sizeStr, colX[0], colX[1], y)
            drawCellText(canvas, sieve.name, colX[1], colX[2], y)
            drawCellText(canvas, String.format("%.1f", sieve.getRetainedDouble()), colX[2], colX[3], y)
            val pctRetStr = if (sieve.name == "Pan") "-" else String.format("%.1f", sieve.percentRetained)
            drawCellText(canvas, pctRetStr, colX[3], colX[4], y)

            val pctPassStr = if (sieve.name == "Pan") "-" else String.format("%.1f", sieve.percentPassing)
            val oldTypeface = paintTextNormal.typeface
            paintTextNormal.typeface = Typeface.DEFAULT_BOLD
            drawCellText(canvas, pctPassStr, colX[4], colX[5], y)
            paintTextNormal.typeface = oldTypeface

            // Specifications Column
            var specStr = "-"
            if (!(sieve.name == "Pan") && spec != null) {
                val limit = spec.limits.find { abs(it.sizeMm - sieve.sizeMm) < 0.0001 }
                if (limit != null) {
                    specStr = "${limit.minPassing.toInt()}-${limit.maxPassing.toInt()}"
                }
            }
            drawCellText(canvas, specStr, colX[5], colX[6], y)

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

        var currentVal = xMin
        while (currentVal <= xMax * 1.01) {
            val xPos = getXPos(currentVal, graphLeft, graphWidth, logMax, logRange)
            canvas.drawLine(xPos, graphTop, xPos, graphBottom, paintGridMajor)
            
            val label = if (currentVal >= 1) currentVal.toInt().toString() else currentVal.toString()
            canvas.drawText(label, xPos, graphBottom + 12f, paintTextSmall)
            currentVal *= 10.0
        }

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
        
        val boxRect = RectF(margin, y, margin + boxWidth, y + SUMMARY_BOX_HEIGHT)
        canvas.drawRect(boxRect, paintBoxBg)
        canvas.drawRect(boxRect, paintLine)

        var currentY = y + 20f
        paintTextTitle.textAlign = Paint.Align.LEFT
        canvas.drawText("SUMMARY & CLASSIFICATION", margin + 15f, currentY, paintTextTitle)
        
        currentY += 25f
        val col1 = margin + 15f
        val col2 = margin + boxWidth * 0.35f
        val col3 = margin + boxWidth * 0.70f

        paintTextBold.textAlign = Paint.Align.LEFT
        paintTextNormal.textAlign = Paint.Align.LEFT

        // D-Values
        canvas.drawText("D10: ${formatD(result.d10)} mm", col1, currentY, paintTextNormal)
        canvas.drawText("D30: ${formatD(result.d30)} mm", col2, currentY, paintTextNormal)
        canvas.drawText("D60: ${formatD(result.d60)} mm", col3, currentY, paintTextNormal)

        currentY += 20f
        // Cu, Cc
        canvas.drawText("Cu: ${formatD(result.cu)}", col1, currentY, paintTextNormal)
        canvas.drawText("Cc: ${formatD(result.cc)}", col2, currentY, paintTextNormal)

        currentY += 20f
        // Fractions
        canvas.drawText("Gravel: ${String.format("%.1f", result.percentGravel)}%", col1, currentY, paintTextNormal)
        canvas.drawText("Sand: ${String.format("%.1f", result.percentSand)}%", col2, currentY, paintTextNormal)
        canvas.drawText("Fines: ${String.format("%.1f", result.percentFines)}%", col3, currentY, paintTextNormal)

        // Classifications - Separated
        if (result.classification != null) {
            currentY += 30f
            val uscs = result.classification.uscs
            val aashto = result.classification.aashto
            
            // USCS Section - Modified to split into two lines
            canvas.drawText("USCS Classification:", col1, currentY, paintTextBold)
            canvas.drawText(uscs.groupSymbol, col1 + 130f, currentY, paintTextBold) // Symbol on first line
            
            currentY += 15f
            canvas.drawText(uscs.groupNameFallback, col1, currentY, paintTextNormal) // Description on second line
            
            currentY += 25f
            // AASHTO Section
            canvas.drawText("AASHTO Classification:", col1, currentY, paintTextBold)
            canvas.drawText("${aashto.groupName} (${aashto.groupIndex}) - ${aashto.descriptionFallback}", col1 + 130f, currentY, paintTextNormal)
            
            // Atterberg Limits (if provided)
            if (report.parameters.liquidLimit.isNotEmpty()) {
                currentY += 25f
                val paintAtterberg = Paint(paintTextNormal).apply { textSize = 9f; textAlign = Paint.Align.LEFT }
                canvas.drawText("Atterberg Limits:  LL: ${report.parameters.liquidLimit}   PL: ${report.parameters.plasticLimit}   PI: ${report.parameters.getPI()}", col1, currentY, paintAtterberg)
            }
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
}