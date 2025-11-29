package com.example.soillab.reports.engine.renderers

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import com.example.soillab.liquidlimittest.AtterbergReport
import java.util.Locale
import kotlin.math.abs
import kotlin.math.log10

class AtterbergReportRenderer {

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

    private val paintDashed = Paint().apply {
        color = Color.DKGRAY
        strokeWidth = 1f
        style = Paint.Style.STROKE
        pathEffect = DashPathEffect(floatArrayOf(5f, 5f), 0f)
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

    fun renderPageOne(canvas: Canvas, startY: Float, width: Float, report: AtterbergReport) {
        var currentY = startY

        // 1. Summary Box
        drawSummaryBox(canvas, currentY, width, report)
        currentY += SUMMARY_BOX_HEIGHT + 25f

        // 2. Tables
        drawDataTables(canvas, currentY, width, report)
    }

    fun renderPageTwo(canvas: Canvas, startY: Float, width: Float, report: AtterbergReport) {
        var currentY = startY

        // 1. Chart (Flow Curve)
        drawFlowCurve(canvas, currentY, width, report)
        currentY += GRAPH_HEIGHT + 40f
        
        // 2. Chart (Plasticity Chart)
        drawPlasticityChart(canvas, currentY, width, report)
    }

    private fun drawSummaryBox(canvas: Canvas, y: Float, width: Float, report: AtterbergReport) {
        val result = report.calculationResult ?: return
        val rect = RectF(40f, y, 40f + width, y + SUMMARY_BOX_HEIGHT)
        canvas.drawRect(rect, paintBoxBg)
        canvas.drawRect(rect, paintLine)

        var currentY = y + 25f
        val leftMargin = 55f
        val col1 = leftMargin
        val col2 = leftMargin + width * 0.5f

        paintTextTitle.textAlign = Paint.Align.LEFT
        canvas.drawText("RESULTS (ASTM D4318 / AASHTO T89)", col1, currentY, paintTextTitle)
        currentY += 25f

        paintTextBold.textAlign = Paint.Align.LEFT
        paintTextNormal.textAlign = Paint.Align.LEFT

        // LL, PL, PI
        val llStr = result.liquidLimit?.let { String.format(Locale.US, "%.1f", it) } ?: "N/P"
        val plStr = result.plasticLimit?.let { String.format(Locale.US, "%.1f", it) } ?: "N/P"
        val piStr = result.plasticityIndex?.let { String.format(Locale.US, "%.1f", it) } ?: "N/P"
        
        val flowIndexStr = calculateFlowIndex(result.bestFitLine)?.let { String.format(Locale.US, "%.2f", it) } ?: "-"

        canvas.drawText("Liquid Limit (LL):", col1, currentY, paintTextBold)
        canvas.drawText("$llStr %", col1 + 100f, currentY, paintTextNormal)

        canvas.drawText("Plastic Limit (PL):", col1 + 180f, currentY, paintTextBold)
        canvas.drawText("$plStr %", col1 + 280f, currentY, paintTextNormal)

        canvas.drawText("Plasticity Index (PI):", col1 + 360f, currentY, paintTextBold)
        canvas.drawText("$piStr %", col1 + 470f, currentY, paintTextNormal)

        currentY += 25f
        canvas.drawText("Flow Index (If):", col1, currentY, paintTextBold)
        canvas.drawText(flowIndexStr, col1 + 100f, currentY, paintTextNormal)
        
        val r2Str = result.correlationCoefficient?.let { String.format(Locale.US, "%.4f", it) } ?: "-"
        canvas.drawText("Coeff. of Determination (R²):", col1 + 180f, currentY, paintTextBold)
        canvas.drawText(r2Str, col1 + 360f, currentY, paintTextNormal)
    }

    private fun calculateFlowIndex(bestFitLine: List<com.example.soillab.liquidlimittest.DataPoint>): Float? {
        if (bestFitLine.size < 2) return null
        val p1 = bestFitLine[0]
        val p2 = bestFitLine.last()
        val logN1 = log10(p1.blows.toDouble())
        val logN2 = log10(p2.blows.toDouble())
        if (abs(logN2 - logN1) < 1e-6) return null
        val m = (p2.waterContent - p1.waterContent) / (logN2 - logN1)
        return (-m).toFloat()
    }

    private fun drawFlowCurve(canvas: Canvas, topY: Float, width: Float, report: AtterbergReport) {
        val margin = 40f
        val graphLeft = margin + 35f
        val graphRight = margin + width - 10f
        val graphBottom = topY + GRAPH_HEIGHT
        val graphTop = topY + 25f
        val graphWidth = graphRight - graphLeft
        val graphHeight = graphBottom - graphTop

        paintTextTitle.textAlign = Paint.Align.CENTER
        canvas.drawText("FLOW CURVE (Semi-Log Plot)", margin + width / 2, topY + 12f, paintTextTitle)

        val graphRect = RectF(graphLeft, graphTop, graphRight, graphBottom)
        canvas.drawRect(graphRect, paintLine)

        val minBlows = 10.0
        val maxBlows = 100.0
        val logMin = log10(minBlows)
        val logMax = log10(maxBlows)
        val logRange = logMax - logMin

        var currentVal = 10.0
        while (currentVal <= 100.0) {
            val xPos = getXPos(currentVal, graphLeft, graphWidth, logMax, logRange, logMin)
            canvas.drawLine(xPos, graphTop, xPos, graphBottom, paintGridMajor)
            
            if (currentVal % 10.0 == 0.0) {
                canvas.drawText(currentVal.toInt().toString(), xPos, graphBottom + 12f, paintTextSmall)
            }
            currentVal += if(currentVal < 20) 1.0 else if(currentVal < 50) 5.0 else 10.0
        }

        val points = report.calculationResult?.points ?: emptyList()
        val allMc = points.map { it.waterContent }
        val minMc = if (allMc.isNotEmpty()) (allMc.minOrNull() ?: 0f) - 2f else 0f
        val maxMc = if (allMc.isNotEmpty()) (allMc.maxOrNull() ?: 0f) + 2f else 50f
        val mcRange = maxMc - minMc

        val yStep = if (mcRange > 20) 5.0 else if (mcRange > 10) 2.0 else 1.0
        var cy = minMc.toDouble()
        cy = (cy / yStep).toInt() * yStep
        
        while (cy <= maxMc + yStep) {
            if (cy < minMc) { cy += yStep; continue }
            val yPos = graphBottom - ((cy - minMc) / mcRange * graphHeight).toFloat()
            if (yPos >= graphTop && yPos <= graphBottom) {
                canvas.drawLine(graphLeft, yPos, graphRight, yPos, paintGridMajor)
                paintTextSmall.textAlign = Paint.Align.RIGHT
                canvas.drawText(String.format(Locale.US, "%.0f", cy), graphLeft - 5f, yPos + 3f, paintTextSmall)
            }
            cy += yStep
        }

        paintTextNormal.textAlign = Paint.Align.CENTER
        canvas.drawText("Number of Blows (N)", graphLeft + graphWidth/2, graphBottom + 28f, paintTextNormal)

        canvas.save()
        canvas.rotate(-90f, graphLeft - 28f, graphTop + graphHeight/2)
        canvas.drawText("Moisture Content (%)", graphLeft - 28f, graphTop + graphHeight/2, paintTextNormal)
        canvas.restore()

        points.forEach { p ->
            if (p.blows >= 10 && p.blows <= 100) {
                val x = getXPos(p.blows.toDouble(), graphLeft, graphWidth, logMax, logRange, logMin)
                val y = graphBottom - ((p.waterContent - minMc) / mcRange * graphHeight).toFloat()
                canvas.drawCircle(x, y, 4f, paintPoint)
            }
        }

        val bestFit = report.calculationResult?.bestFitLine ?: emptyList()
        if (bestFit.isNotEmpty()) {
            val path = Path()
            var first = true
            bestFit.forEach { p ->
                if (p.blows >= 10 && p.blows <= 100) {
                    val x = getXPos(p.blows.toDouble(), graphLeft, graphWidth, logMax, logRange, logMin)
                    val y = graphBottom - ((p.waterContent - minMc) / mcRange * graphHeight).toFloat()
                    if (first) { path.moveTo(x, y); first = false } else { path.lineTo(x, y) }
                }
            }
            canvas.drawPath(path, paintCurve)
            
            val ll = report.calculationResult?.liquidLimit
            if (ll != null && ll >= minMc && ll <= maxMc) {
                val x25 = getXPos(25.0, graphLeft, graphWidth, logMax, logRange, logMin)
                val yLL = graphBottom - ((ll - minMc) / mcRange * graphHeight).toFloat()
                
                val pathV = Path().apply { moveTo(x25, graphBottom); lineTo(x25, yLL) }
                canvas.drawPath(pathV, paintDashed)
                
                val pathH = Path().apply { moveTo(graphLeft, yLL); lineTo(x25, yLL) }
                canvas.drawPath(pathH, paintDashed)
                
                paintTextSmall.textAlign = Paint.Align.LEFT
                canvas.drawText("LL = ${String.format(Locale.US, "%.1f", ll)}", x25 + 5f, yLL - 5f, paintTextSmall)
            }
        }
    }
    
    private fun drawPlasticityChart(canvas: Canvas, topY: Float, width: Float, report: AtterbergReport) {
        val margin = 40f
        val graphLeft = margin + 35f
        val graphRight = margin + width - 10f
        val graphBottom = topY + GRAPH_HEIGHT
        val graphTop = topY + 25f
        val graphWidth = graphRight - graphLeft
        val graphHeight = graphBottom - graphTop

        paintTextTitle.textAlign = Paint.Align.CENTER
        canvas.drawText("PLASTICITY CHART (ASTM D2487)", margin + width / 2, topY + 12f, paintTextTitle)

        val graphRect = RectF(graphLeft, graphTop, graphRight, graphBottom)
        canvas.drawRect(graphRect, paintLine)

        // Axis Ranges
        val minLL = 0f
        val maxLL = 100f
        val minPI = 0f
        val maxPI = 60f

        // Draw Grid Lines X
        var cx = minLL
        while (cx <= maxLL) {
            val xPos = graphLeft + (cx / maxLL) * graphWidth
            canvas.drawLine(xPos, graphTop, xPos, graphBottom, paintGridMajor)
            if (cx % 10 == 0f) {
                canvas.drawText(cx.toInt().toString(), xPos, graphBottom + 12f, paintTextSmall)
            }
            cx += 10f
        }

        // Draw Grid Lines Y
        var cy = minPI
        while (cy <= maxPI) {
            val yPos = graphBottom - (cy / maxPI) * graphHeight
            canvas.drawLine(graphLeft, yPos, graphRight, yPos, paintGridMajor)
            paintTextSmall.textAlign = Paint.Align.RIGHT
            canvas.drawText(cy.toInt().toString(), graphLeft - 5f, yPos + 3f, paintTextSmall)
            cy += 10f
        }

        paintTextNormal.textAlign = Paint.Align.CENTER
        canvas.drawText("Liquid Limit (LL)", graphLeft + graphWidth/2, graphBottom + 28f, paintTextNormal)

        canvas.save()
        canvas.rotate(-90f, graphLeft - 28f, graphTop + graphHeight/2)
        canvas.drawText("Plasticity Index (PI)", graphLeft - 28f, graphTop + graphHeight/2, paintTextNormal)
        canvas.restore()

        // Draw A-Line: PI = 0.73(LL-20)
        // Starts at LL=20, PI=0
        val aLinePath = Path()
        var started = false
        for (ll in 20..100) {
            val pi = 0.73f * (ll - 20)
            if (pi <= maxPI) {
                val x = graphLeft + (ll / maxLL) * graphWidth
                val y = graphBottom - (pi / maxPI) * graphHeight
                if (!started) { aLinePath.moveTo(x, y); started = true } else { aLinePath.lineTo(x, y) }
            }
        }
        val paintALine = Paint(paintCurve).apply { color = Color.DKGRAY; strokeWidth = 2f }
        canvas.drawPath(aLinePath, paintALine)
        
        // Label A-Line
        canvas.drawTextOnPath("A-Line", aLinePath, 100f, -5f, paintTextSmall)

        // Draw U-Line: PI = 0.9(LL-8)
        val uLinePath = Path()
        started = false
        for (ll in 8..100) {
            val pi = 0.9f * (ll - 8)
            if (pi <= maxPI) {
                val x = graphLeft + (ll / maxLL) * graphWidth
                val y = graphBottom - (pi / maxPI) * graphHeight
                if (!started) { uLinePath.moveTo(x, y); started = true } else { uLinePath.lineTo(x, y) }
            }
        }
        val paintULine = Paint(paintDashed).apply { color = Color.GRAY }
        canvas.drawPath(uLinePath, paintULine)
        canvas.drawTextOnPath("U-Line", uLinePath, 100f, -5f, paintTextSmall)

        // Plot Result Point
        val llRes = report.calculationResult?.liquidLimit
        val piRes = report.calculationResult?.plasticityIndex
        if (llRes != null && piRes != null && llRes <= maxLL && piRes <= maxPI) {
            val x = graphLeft + (llRes / maxLL) * graphWidth
            val y = graphBottom - (piRes / maxPI) * graphHeight
            
            // Draw Point
            canvas.drawCircle(x, y, 6f, paintPoint)
            
            // Draw Label
            paintTextBold.textAlign = Paint.Align.LEFT
            canvas.drawText("  (${String.format(Locale.US, "%.1f", llRes)}, ${String.format(Locale.US, "%.1f", piRes)})", x, y - 10f, paintTextBold)
        }
    }

    private fun drawDataTables(canvas: Canvas, startY: Float, width: Float, report: AtterbergReport) {
        var currentY = startY
        val margin = 40f
        val tableWidth = width / 2 - 10f

        // Liquid Limit Table (Left)
        drawLLTable(canvas, currentY, margin, tableWidth, report.llSamples)

        // Plastic Limit Table (Right)
        drawPLTable(canvas, currentY, margin + width / 2 + 10f, tableWidth, report.plSamples)
    }

    private fun drawLLTable(canvas: Canvas, y: Float, x: Float, width: Float, samples: List<com.example.soillab.liquidlimittest.LiquidLimitSample>) {
        var currentY = y
        val headerHeight = TABLE_HEADER_HEIGHT
        
        paintTextBold.textAlign = Paint.Align.LEFT
        canvas.drawText("Liquid Limit Data", x, currentY - 5f, paintTextBold)
        
        val headers = listOf("Blows (N)", "Water Content (%)")
        val colWidth = width / 2
        
        // Header
        val headerRect = RectF(x, currentY, x + width, currentY + headerHeight)
        canvas.drawRect(headerRect, Paint().apply { color = Color.parseColor("#E0E0E0"); style = Paint.Style.FILL })
        canvas.drawRect(headerRect, paintLine)
        
        paintTextBold.textAlign = Paint.Align.CENTER
        canvas.drawText(headers[0], x + colWidth/2, currentY + 18f, paintTextBold)
        canvas.drawText(headers[1], x + width - colWidth/2, currentY + 18f, paintTextBold)
        canvas.drawLine(x + colWidth, currentY, x + colWidth, currentY + headerHeight, paintLine)
        
        currentY += headerHeight
        
        paintTextNormal.textAlign = Paint.Align.CENTER
        samples.forEachIndexed { i, s ->
            val rowRect = RectF(x, currentY, x + width, currentY + TABLE_ROW_HEIGHT)
            if (i % 2 == 1) canvas.drawRect(rowRect, paintTableFillOdd)
            canvas.drawRect(rowRect, paintLine)
            
            canvas.drawText(s.blows, x + colWidth/2, currentY + 15f, paintTextNormal)
            canvas.drawText(s.waterContent, x + width - colWidth/2, currentY + 15f, paintTextNormal)
            canvas.drawLine(x + colWidth, currentY, x + colWidth, currentY + TABLE_ROW_HEIGHT, paintLine)
            
            currentY += TABLE_ROW_HEIGHT
        }
    }

    private fun drawPLTable(canvas: Canvas, y: Float, x: Float, width: Float, samples: List<com.example.soillab.liquidlimittest.PlasticLimitSample>) {
        var currentY = y
        val headerHeight = TABLE_HEADER_HEIGHT
        
        paintTextBold.textAlign = Paint.Align.LEFT
        canvas.drawText("Plastic Limit Data", x, currentY - 5f, paintTextBold)
        
        val headers = listOf("Sample No.", "Water Content (%)")
        val colWidth = width / 2
        
        // Header
        val headerRect = RectF(x, currentY, x + width, currentY + headerHeight)
        canvas.drawRect(headerRect, Paint().apply { color = Color.parseColor("#E0E0E0"); style = Paint.Style.FILL })
        canvas.drawRect(headerRect, paintLine)
        
        paintTextBold.textAlign = Paint.Align.CENTER
        canvas.drawText(headers[0], x + colWidth/2, currentY + 18f, paintTextBold)
        canvas.drawText(headers[1], x + width - colWidth/2, currentY + 18f, paintTextBold)
        canvas.drawLine(x + colWidth, currentY, x + colWidth, currentY + headerHeight, paintLine)
        
        currentY += headerHeight
        
        paintTextNormal.textAlign = Paint.Align.CENTER
        samples.forEachIndexed { i, s ->
            val rowRect = RectF(x, currentY, x + width, currentY + TABLE_ROW_HEIGHT)
            if (i % 2 == 1) canvas.drawRect(rowRect, paintTableFillOdd)
            canvas.drawRect(rowRect, paintLine)
            
            canvas.drawText((i + 1).toString(), x + colWidth/2, currentY + 15f, paintTextNormal)
            canvas.drawText(s.waterContent, x + width - colWidth/2, currentY + 15f, paintTextNormal)
            canvas.drawLine(x + colWidth, currentY, x + colWidth, currentY + TABLE_ROW_HEIGHT, paintLine)
            
            currentY += TABLE_ROW_HEIGHT
        }
    }

    private fun getXPos(value: Double, left: Float, width: Float, logMax: Double, logRange: Double, logMin: Double): Float {
        val logVal = log10(value)
        val ratio = (logVal - logMin) / logRange
        return (left + (ratio * width)).toFloat()
    }
}
