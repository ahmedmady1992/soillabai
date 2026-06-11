package com.example.soillab.reports.engine.renderers

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import androidx.core.graphics.toColorInt
import androidx.core.graphics.withRotation
import com.example.soillab.R
import com.example.soillab.liquidlimittest.AtterbergDataPoint
import com.example.soillab.liquidlimittest.AtterbergReport
import com.example.soillab.liquidlimittest.LiquidLimitSample
import com.example.soillab.liquidlimittest.PlasticLimitSample
import java.util.Locale
import kotlin.math.abs
import kotlin.math.log10

class AtterbergReportRenderer(private val context: Context) {

    // --- Configuration ---
    private val tableHeaderHeight = 28f
    private val tableRowHeight = 22f
    private val graphHeight = 280f
    private val summaryBoxHeight = 120f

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
        color = "#F9F9F9".toColorInt()
        style = Paint.Style.FILL
    }

    private val paintBoxBg = Paint().apply {
        color = "#F0F4F8".toColorInt()
        style = Paint.Style.FILL
    }

    fun renderPageOne(canvas: Canvas, startY: Float, width: Float, report: AtterbergReport) {
        var currentY = startY

        // 1. Summary Box
        drawSummaryBox(canvas, currentY, width, report)
        currentY += summaryBoxHeight + 25f

        // 2. Tables
        drawDataTables(canvas, currentY, width, report)
    }

    fun renderPageTwo(canvas: Canvas, startY: Float, width: Float, report: AtterbergReport) {
        var currentY = startY

        // 1. Chart (Flow Curve)
        drawFlowCurve(canvas, currentY, width, report)
        currentY += graphHeight + 40f
        
        // 2. Chart (Plasticity Chart)
        drawPlasticityChart(canvas, currentY, width, report)
    }

    private fun drawSummaryBox(canvas: Canvas, y: Float, width: Float, report: AtterbergReport) {
        val result = report.calculationResult
        val rect = RectF(40f, y, 40f + width, y + summaryBoxHeight + 25f) // Slightly taller
        canvas.drawRect(rect, paintBoxBg)
        canvas.drawRect(rect, paintLine)

        var currentY = y + 25f
        val leftMargin = 55f

        paintTextTitle.textAlign = Paint.Align.LEFT
        canvas.drawText(context.getString(R.string.rep_results_astm), leftMargin, currentY, paintTextTitle)
        currentY += 25f

        paintTextBold.textAlign = Paint.Align.LEFT
        paintTextNormal.textAlign = Paint.Align.LEFT

        // LL, PL, PI
        val llStr = result?.liquidLimit?.let { String.format(Locale.US, "%.1f", it) } ?: "N/A"
        val plStr = result?.plasticLimit?.let { String.format(Locale.US, "%.1f", it) } ?: "N/A"
        val piStr = result?.plasticityIndex?.let { String.format(Locale.US, "%.1f", it) } ?: "N/A"
        
        val flowIndexStr = result?.bestFitLine?.let { calculateFlowIndex(it)?.let { flowIndex -> String.format(Locale.US, "%.2f", flowIndex) } } ?: "N/A"


        canvas.drawText("${context.getString(R.string.rep_liquid_limit)}:", leftMargin, currentY, paintTextBold)
        canvas.drawText("$llStr %", leftMargin + 100f, currentY, paintTextNormal)

        canvas.drawText("${context.getString(R.string.rep_plastic_limit)}:", leftMargin + 180f, currentY, paintTextBold)
        canvas.drawText("$plStr %", leftMargin + 280f, currentY, paintTextNormal)

        canvas.drawText("${context.getString(R.string.rep_plasticity_index)}:", leftMargin + 360f, currentY, paintTextBold)
        canvas.drawText("$piStr %", leftMargin + 470f, currentY, paintTextNormal)

        currentY += 25f
        canvas.drawText("${context.getString(R.string.rep_flow_index)}:", leftMargin, currentY, paintTextBold)
        canvas.drawText(flowIndexStr, leftMargin + 100f, currentY, paintTextNormal)
        
        val r2Str = result?.correlationCoefficient?.let { String.format(Locale.US, "%.4f", it) } ?: "N/A"
        canvas.drawText("${context.getString(R.string.rep_correlation_coeff)}:", leftMargin + 180f, currentY, paintTextBold)
        canvas.drawText(r2Str, leftMargin + 360f, currentY, paintTextNormal)
        
        // Add Soil Classification
        currentY += 25f
        val classLabel = context.getString(R.string.soil_classification)
        val classVal = result?.advancedAnalysis?.mainClassification ?: "N/A"
        canvas.drawText("$classLabel:", leftMargin, currentY, paintTextBold)
        canvas.drawText(classVal, leftMargin + 110f, currentY, paintTextBold.apply { color = "#1565C0".toColorInt() }) // Use engineering blue
        paintTextBold.color = Color.BLACK // Reset
    }

    private fun calculateFlowIndex(bestFitLine: List<AtterbergDataPoint>): Float? {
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
        val graphBottom = topY + graphHeight
        val graphTop = topY + 25f
        val graphWidth = graphRight - graphLeft
        val graphHeight = graphBottom - graphTop

        paintTextTitle.textAlign = Paint.Align.CENTER
        canvas.drawText(context.getString(R.string.rep_flow_curve_title), margin + width / 2, topY + 12f, paintTextTitle)

        val graphRect = RectF(graphLeft, graphTop, graphRight, graphBottom)
        canvas.drawRect(graphRect, paintLine)

        val minBlows = 10.0
        val maxBlows = 100.0
        val logMin = log10(minBlows)
        val logMax = log10(maxBlows)
        val logRange = logMax - logMin

        var currentVal = 10.0
        while (currentVal <= 100.0) {
            val xPos = getXPos(currentVal, graphLeft, graphWidth, logRange, logMin)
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
            if (yPos in graphTop..graphBottom) {
                canvas.drawLine(graphLeft, yPos, graphRight, yPos, paintGridMajor)
                paintTextSmall.textAlign = Paint.Align.RIGHT
                canvas.drawText(String.format(Locale.US, "%.0f", cy), graphLeft - 5f, yPos + 3f, paintTextSmall)
            }
            cy += yStep
        }

        paintTextNormal.textAlign = Paint.Align.CENTER
        canvas.drawText(context.getString(R.string.rep_number_of_blows), graphLeft + graphWidth/2, graphBottom + 28f, paintTextNormal)

        canvas.withRotation(-90f, graphLeft - 28f, graphTop + graphHeight / 2) {
            canvas.drawText(context.getString(R.string.rep_water_content_pct), graphLeft - 28f, graphTop + graphHeight / 2, paintTextNormal)
        }

        points.forEach { p ->
            if (p.blows in 10f..100f) {
                val x = getXPos(p.blows.toDouble(), graphLeft, graphWidth, logRange, logMin)
                val y = graphBottom - (p.waterContent - minMc) / mcRange * graphHeight
                canvas.drawCircle(x, y, 4f, paintPoint)
            }
        }

        val bestFit = report.calculationResult?.bestFitLine ?: emptyList()
        if (bestFit.isNotEmpty()) {
            val path = Path()
            var first = true
            bestFit.forEach { p ->
                if (p.blows in 10f..100f) {
                    val x = getXPos(p.blows.toDouble(), graphLeft, graphWidth, logRange, logMin)
                    val y = graphBottom - (p.waterContent - minMc) / mcRange * graphHeight
                    if (first) { path.moveTo(x, y); first = false } else { path.lineTo(x, y) }
                }
            }
            canvas.drawPath(path, paintCurve)
            
            val ll = report.calculationResult?.liquidLimit
            if (ll != null && ll in minMc..maxMc) {
                val x25 = getXPos(25.0, graphLeft, graphWidth, logRange, logMin)
                val yLL = graphBottom - (ll - minMc) / mcRange * graphHeight
                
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
        val graphBottom = topY + graphHeight
        val graphTop = topY + 25f
        val graphWidth = graphRight - graphLeft
        val graphHeight = graphBottom - graphTop

        paintTextTitle.textAlign = Paint.Align.CENTER
        canvas.drawText(context.getString(R.string.rep_plasticity_chart_title), margin + width / 2, topY + 12f, paintTextTitle)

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
        canvas.drawText(context.getString(R.string.rep_liquid_limit), graphLeft + graphWidth/2, graphBottom + 28f, paintTextNormal)

        canvas.withRotation(-90f, graphLeft - 28f, graphTop + graphHeight / 2) {
            canvas.drawText(context.getString(R.string.rep_plasticity_index), graphLeft - 28f, graphTop + graphHeight / 2, paintTextNormal)
        }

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

        // Liquid Limit Table (Full Width)
        drawLLTable(canvas, currentY, margin, width, report.llSamples)
        currentY += (report.llSamples.size * tableRowHeight) + tableHeaderHeight + 25f

        // Plastic Limit Table (Full Width)
        drawPLTable(canvas, currentY, margin, width, report.plSamples)
    }

    private fun drawLLTable(canvas: Canvas, y: Float, x: Float, width: Float, samples: List<LiquidLimitSample>) {
        var currentY = y
        val isRtl = context.resources.configuration.layoutDirection == android.view.View.LAYOUT_DIRECTION_RTL
        
        paintTextBold.textAlign = if (isRtl) Paint.Align.RIGHT else Paint.Align.LEFT
        val titleX = if (isRtl) x + width else x
        canvas.drawText(context.getString(R.string.rep_ll_data_title), titleX, currentY - 5f, paintTextBold)
        
        val headers = listOf(
            context.getString(R.string.blows),
            "Can #",
            "Tare (g)",
            "Wet+Can",
            "Dry+Can",
            "W.C (%)"
        )
        val cols = headers.size
        val colWidth = width / cols
        
        // Header
        val headerRect = RectF(x, currentY, x + width, currentY + tableHeaderHeight)
        canvas.drawRect(headerRect, Paint().apply { color = "#8D6E63".toColorInt(); style = Paint.Style.FILL })
        canvas.drawRect(headerRect, paintLine)
        
        val rtlHeaders = if (isRtl) headers.reversed() else headers
        
        paintTextBold.textAlign = Paint.Align.CENTER
        paintTextBold.color = Color.WHITE
        rtlHeaders.forEachIndexed { i, h ->
            canvas.drawText(h, x + (i * colWidth) + colWidth/2, currentY + 18f, paintTextBold)
            if (i > 0) canvas.drawLine(x + (i * colWidth), currentY, x + (i * colWidth), currentY + tableHeaderHeight, paintLine)
        }
        paintTextBold.color = Color.BLACK
        
        currentY += tableHeaderHeight
        
        paintTextNormal.textAlign = Paint.Align.CENTER
        samples.forEachIndexed { i, s ->
            val rowRect = RectF(x, currentY, x + width, currentY + tableRowHeight)
            if (i % 2 == 1) canvas.drawRect(rowRect, paintTableFillOdd)
            canvas.drawRect(rowRect, paintLine)
            
            val rowData = listOf(s.blows, s.containerId, s.massContainer, s.massWetSoil, s.massDrySoil, s.waterContent)
            val rtlRowData = if (isRtl) rowData.reversed() else rowData
            
            rtlRowData.forEachIndexed { j, data ->
                canvas.drawText(data, x + (j * colWidth) + colWidth/2, currentY + 15f, paintTextNormal)
                if (j > 0) canvas.drawLine(x + (j * colWidth), currentY, x + (j * colWidth), currentY + tableRowHeight, paintLine)
            }
            currentY += tableRowHeight
        }
    }

    private fun drawPLTable(canvas: Canvas, y: Float, x: Float, width: Float, samples: List<PlasticLimitSample>) {
        var currentY = y
        val isRtl = context.resources.configuration.layoutDirection == android.view.View.LAYOUT_DIRECTION_RTL
        
        paintTextBold.textAlign = if (isRtl) Paint.Align.RIGHT else Paint.Align.LEFT
        val titleX = if (isRtl) x + width else x
        canvas.drawText(context.getString(R.string.rep_pl_data_title), titleX, currentY - 5f, paintTextBold)
        
        val headers = listOf("Sample", "Can #", "Tare (g)", "Wet+Can", "Dry+Can", "W.C (%)")
        val cols = headers.size
        val colWidth = width / cols
        
        // Header
        val headerRect = RectF(x, currentY, x + width, currentY + tableHeaderHeight)
        canvas.drawRect(headerRect, Paint().apply { color = "#8D6E63".toColorInt(); style = Paint.Style.FILL })
        canvas.drawRect(headerRect, paintLine)
        
        val rtlHeaders = if (isRtl) headers.reversed() else headers

        paintTextBold.textAlign = Paint.Align.CENTER
        paintTextBold.color = Color.WHITE
        rtlHeaders.forEachIndexed { i, h ->
            canvas.drawText(h, x + (i * colWidth) + colWidth/2, currentY + 18f, paintTextBold)
            if (i > 0) canvas.drawLine(x + (i * colWidth), currentY, x + (i * colWidth), currentY + tableHeaderHeight, paintLine)
        }
        paintTextBold.color = Color.BLACK
        
        currentY += tableHeaderHeight
        
        paintTextNormal.textAlign = Paint.Align.CENTER
        samples.forEachIndexed { i, s ->
            val rowRect = RectF(x, currentY, x + width, currentY + tableRowHeight)
            if (i % 2 == 1) canvas.drawRect(rowRect, paintTableFillOdd)
            canvas.drawRect(rowRect, paintLine)
            
            val rowData = listOf((i + 1).toString(), s.containerId, s.massContainer, s.massWetSoil, s.massDrySoil, s.waterContent)
            val rtlRowData = if (isRtl) rowData.reversed() else rowData

            rtlRowData.forEachIndexed { j, data ->
                canvas.drawText(data, x + (j * colWidth) + colWidth/2, currentY + 15f, paintTextNormal)
                if (j > 0) canvas.drawLine(x + (j * colWidth), currentY, x + (j * colWidth), currentY + tableRowHeight, paintLine)
            }
            currentY += tableRowHeight
        }
    }

    private fun getXPos(value: Double, left: Float, width: Float, logRange: Double, logMin: Double): Float {
        val logVal = log10(value)
        val ratio = (logVal - logMin) / logRange
        return (left + (ratio * width)).toFloat()
    }
}
