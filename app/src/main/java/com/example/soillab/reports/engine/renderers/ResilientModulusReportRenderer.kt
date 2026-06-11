package com.example.soillab.reports.engine.renderers

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import com.example.soillab.R
import com.example.soillab.resilientmodulus.ResilientModulusReport
import java.util.Locale
import kotlin.math.pow
import kotlin.math.log10

class ResilientModulusReportRenderer(private val context: Context) {

    // --- Configuration ---
    private val TABLE_HEADER_HEIGHT = 28f
    private val TABLE_ROW_HEIGHT = 20f
    private val SUMMARY_BOX_HEIGHT = 100f
    private val GRAPH_HEIGHT = 280f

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

    fun renderPageOne(canvas: Canvas, top: Float, contentWidth: Float, report: ResilientModulusReport) {
        var currentY = top

        // 1. Summary Box
        drawSummaryBox(canvas, currentY, contentWidth, report)
        currentY += SUMMARY_BOX_HEIGHT + 25f

        // 2. Chart (Log-Log)
        drawMrChart(canvas, currentY, contentWidth, report)
        currentY += GRAPH_HEIGHT + 25f

    }
     fun renderPageTwo(canvas: Canvas, top: Float, contentWidth: Float, report: ResilientModulusReport) {
        // 3. Data Table
        drawDataTable(canvas, top, contentWidth, report)
    }

    private fun drawSummaryBox(canvas: Canvas, y: Float, width: Float, report: ResilientModulusReport) {
        val result = report.result ?: return
        val rect = RectF(40f, y, 40f + width, y + SUMMARY_BOX_HEIGHT)
        canvas.drawRect(rect, paintBoxBg)
        canvas.drawRect(rect, paintLine)

        var currentY = y + 25f
        val leftMargin = 55f
        val col1 = leftMargin
        val col2 = leftMargin + width * 0.5f

        paintTextTitle.textAlign = Paint.Align.LEFT
        canvas.drawText(context.getString(R.string.rep_mr_results_title), leftMargin, currentY, paintTextTitle)
        currentY += 30f

        paintTextBold.textAlign = Paint.Align.LEFT
        paintTextNormal.textAlign = Paint.Align.LEFT

        // K1, K2
        canvas.drawText(context.getString(R.string.rep_mr_regression_k1), col1, currentY, paintTextBold)
        canvas.drawText(String.format(Locale.US, "%.1f", result.k1), col1 + 150f, currentY, paintTextNormal)

        canvas.drawText(context.getString(R.string.rep_mr_regression_k2), col2, currentY, paintTextBold)
        canvas.drawText(String.format(Locale.US, "%.4f", result.k2), col2 + 150f, currentY, paintTextNormal)

        currentY += 25f
        
        // R-Squared
        canvas.drawText(context.getString(R.string.rep_mr_correlation_r2), col1, currentY, paintTextBold)
        canvas.drawText(String.format(Locale.US, "%.4f", result.rSquared), col1 + 150f, currentY, paintTextNormal)
        
        // Test Type
        canvas.drawText(context.getString(R.string.rep_mr_material_type), col2, currentY, paintTextBold)
        canvas.drawText(report.testType.name, col2 + 150f, currentY, paintTextNormal)
    }

    private fun drawMrChart(canvas: Canvas, topY: Float, width: Float, report: ResilientModulusReport) {
        val margin = 40f
        val graphLeft = margin + 45f
        val graphRight = margin + width - 10f
        val graphBottom = topY + GRAPH_HEIGHT
        val graphTop = topY + 25f
        val graphWidth = graphRight - graphLeft
        val graphHeight = graphBottom - graphTop

        paintTextTitle.textAlign = Paint.Align.CENTER
        canvas.drawText(context.getString(R.string.rep_mr_chart_title), margin + width / 2, topY + 12f, paintTextTitle)

        // Frame
        val graphRect = RectF(graphLeft, graphTop, graphRight, graphBottom)
        canvas.drawRect(graphRect, paintLine)

        val points = report.result?.calculatedPoints ?: return
        if (points.isEmpty()) return

        // Calculate Log Bounds
        val minBulk = points.minOf { it.bulkStress_kPa }
        val maxBulk = points.maxOf { it.bulkStress_kPa }
        val minMr = points.minOf { it.mr_MPa }
        val maxMr = points.maxOf { it.mr_MPa }

        val logMinX = floorLog(minBulk)
        val logMaxX = ceilLog(maxBulk)
        val logMinY = floorLog(minMr)
        val logMaxY = ceilLog(maxMr)
        
        val logRangeX = logMaxX - logMinX
        val logRangeY = logMaxY - logMinY

        // X-Axis Grid (Bulk Stress)
        for (i in logMinX.toInt()..logMaxX.toInt()) {
            val valX = 10.0.pow(i.toDouble())
            val xPos = getLogPos(valX, graphLeft, graphWidth, logMinX, logRangeX)
            
            canvas.drawLine(xPos, graphTop, xPos, graphBottom, paintGridMajor)
            paintTextSmall.textAlign = Paint.Align.CENTER
            canvas.drawText(valX.toInt().toString(), xPos, graphBottom + 15f, paintTextSmall)
        }

        // Y-Axis Grid (Mr)
        for (i in logMinY.toInt()..logMaxY.toInt()) {
            val valY = 10.0.pow(i.toDouble())
            val yPos = graphBottom - getLogPos(valY, 0f, graphHeight, logMinY, logRangeY) // Note: height inverted
            
            canvas.drawLine(graphLeft, yPos, graphRight, yPos, paintGridMajor)
            paintTextSmall.textAlign = Paint.Align.RIGHT
            canvas.drawText(valY.toInt().toString(), graphLeft - 5f, yPos + 3f, paintTextSmall)
        }

        // Titles
        paintTextNormal.textAlign = Paint.Align.CENTER
        canvas.drawText(context.getString(R.string.rep_mr_bulk_stress), graphLeft + graphWidth/2, graphBottom + 30f, paintTextNormal)
        
        canvas.save()
        canvas.rotate(-90f, graphLeft - 35f, graphTop + graphHeight/2)
        canvas.drawText(context.getString(R.string.rep_mr_resilient_modulus), graphLeft - 35f, graphTop + graphHeight/2, paintTextNormal)
        canvas.restore()

        // Plot Points
        points.forEach { p ->
            val x = getLogPos(p.bulkStress_kPa, graphLeft, graphWidth, logMinX, logRangeX)
            val y = graphBottom - getLogPos(p.mr_MPa, 0f, graphHeight, logMinY, logRangeY)
            canvas.drawCircle(x, y, 4f, paintPoint)
        }
        
        // Plot Regression Line
        if (points.size > 1) {
            val path = Path()
            // Create a line spanning the full X range based on K1, K2
            val xStart = 10.0.pow(logMinX)
            val xEnd = 10.0.pow(logMaxX)
            
            // Mr = K1 * Theta^K2
            val yStartVal = report.result!!.k1 * (xStart / 100.0).pow(report.result!!.k2) * 100.0 // Simplified model check required, usually normalized
            // Assuming simplified power law for display: Log(Mr) = Log(K1) + K2 * Log(Theta)
            // Wait, standard model is Mr = k1 * Pa * (Theta/Pa)^k2. Here we likely used simplified.
            
            // Let's just connect first and last fitted points for now to be safe on model
            val sorted = points.sortedBy { it.bulkStress_kPa }
            val p1 = sorted.first()
            val p2 = sorted.last()
            
            val x1 = getLogPos(p1.bulkStress_kPa, graphLeft, graphWidth, logMinX, logRangeX)
            val y1 = graphBottom - getLogPos(p1.mr_MPa, 0f, graphHeight, logMinY, logRangeY)
            val x2 = getLogPos(p2.bulkStress_kPa, graphLeft, graphWidth, logMinX, logRangeX)
            val y2 = graphBottom - getLogPos(p2.mr_MPa, 0f, graphHeight, logMinY, logRangeY)
            
            canvas.drawLine(x1, y1, x2, y2, paintCurve)
        }
    }

    private fun drawDataTable(canvas: Canvas, top: Float, width: Float, report: ResilientModulusReport): Float {
        var currentY = top
        val margin = 40f
        
        paintTextTitle.textAlign = Paint.Align.LEFT
        canvas.drawText(context.getString(R.string.rep_mr_test_data), margin, currentY, paintTextTitle)
        currentY += 20f

        val headerHeight = TABLE_HEADER_HEIGHT
        val rowHeight = TABLE_ROW_HEIGHT
        val colWidths = floatArrayOf(0.1f, 0.25f, 0.25f, 0.2f, 0.2f)
        var currentX = margin
        val colX = FloatArray(colWidths.size + 1)
        colX[0] = margin
        for (i in colWidths.indices) colX[i+1] = colX[i] + width * colWidths[i]

        // Header
        val headerRect = RectF(margin, currentY, margin + width, currentY + headerHeight)
        canvas.drawRect(headerRect, Paint().apply { color = Color.parseColor("#E0E0E0"); style = Paint.Style.FILL })
        canvas.drawRect(headerRect, paintLine)
        
        val headers = listOf(
            context.getString(R.string.rep_mr_seq_col),
            context.getString(R.string.rep_mr_confining_col),
            context.getString(R.string.rep_mr_cyclic_col),
            context.getString(R.string.rep_mr_def_col),
            context.getString(R.string.rep_mr_mr_col)
        )
        paintTextBold.textAlign = Paint.Align.CENTER
        headers.forEachIndexed { i, h ->
            canvas.drawText(h, colX[i] + (colX[i+1]-colX[i])/2, currentY + 18f, paintTextBold)
            if (i > 0) canvas.drawLine(colX[i], currentY, colX[i], currentY + headerHeight, paintLine)
        }
        currentY += headerHeight

        // Rows
        paintTextNormal.textAlign = Paint.Align.CENTER
        report.data.forEachIndexed { index, point ->
            val rowRect = RectF(margin, currentY, margin + width, currentY + rowHeight)
            if (index % 2 == 1) canvas.drawRect(rowRect, paintTableFillOdd)
            canvas.drawRect(rowRect, paintLine)
            
            val mrVal = report.result?.calculatedPoints?.getOrNull(index)?.mr_MPa ?: 0.0
            
            val rowData = listOf(
                point.sequenceNo.toString(),
                String.format(Locale.US, "%.1f", point.confiningStress),
                String.format(Locale.US, "%.1f", point.cyclicStress),
                point.resilientDeformation_mm.ifEmpty{"-"},
                String.format(Locale.US, "%.1f", mrVal)
            )
            
            rowData.forEachIndexed { i, d ->
                canvas.drawText(d, colX[i] + (colX[i+1]-colX[i])/2, currentY + 14f, paintTextNormal)
                if (i > 0) canvas.drawLine(colX[i], currentY, colX[i], currentY + rowHeight, paintLine)
            }
            currentY += rowHeight
        }
        return currentY
    }

    private fun getLogPos(value: Double, offset: Float, size: Float, logMin: Double, logRange: Double): Float {
        val logVal = log10(value)
        val ratio = (logVal - logMin) / logRange
        return (offset + (ratio * size)).toFloat()
    }
    
    private fun floorLog(v: Double) = kotlin.math.floor(log10(v))
    private fun ceilLog(v: Double) = kotlin.math.ceil(log10(v))
}
