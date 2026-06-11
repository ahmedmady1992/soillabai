package com.example.soillab.reports.engine.renderers

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.content.Context
import com.example.soillab.R
import com.example.soillab.proctor.ProctorReport
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.floor

class ProctorReportRenderer(private val context: Context) {

    // --- Configuration ---
    private val TABLE_HEADER_HEIGHT = 25f
    private val TABLE_ROW_HEIGHT = 18f
    private val GRAPH_HEIGHT = 280f
    private val SUMMARY_BOX_HEIGHT = 140f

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
        color = Color.RED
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
        
        paintTextTitle.textAlign = Paint.Align.LEFT
        canvas.drawText(context.getString(R.string.rep_analysis_summary).uppercase(), leftMargin, currentY, paintTextTitle)
        currentY += 25f

        val labelX = leftMargin
        val valueX = leftMargin + 150f
        val labelX2 = leftMargin + width * 0.5f
        val valueX2 = labelX2 + 150f

        paintTextBold.textAlign = Paint.Align.LEFT
        paintTextNormal.textAlign = Paint.Align.LEFT

        // Row 1: Lab Values
        canvas.drawText(context.getString(R.string.rep_lab_max_dry_density) + ":", labelX, currentY, paintTextBold)
        canvas.drawText("${String.format(Locale.US, "%.3f", result.maxDryDensity)} g/cm³", valueX, currentY, paintTextNormal)

        canvas.drawText(context.getString(R.string.rep_lab_opt_moisture) + ":", labelX2, currentY, paintTextBold)
        canvas.drawText("${String.format(Locale.US, "%.1f", result.optimumMoistureContent)} %", valueX2, currentY, paintTextNormal)
        
        currentY += 20f
        
        // Row 2: Correction or Setup Info
        if (result.isCorrectionApplied) {
            canvas.drawText(context.getString(R.string.rep_corrected_mdd) + ":", labelX, currentY, paintTextBold)
            canvas.drawText("${String.format(Locale.US, "%.3f", result.correctedMDD ?: 0f)} g/cm³", valueX, currentY, paintTextNormal)

            canvas.drawText(context.getString(R.string.rep_corrected_omc) + ":", labelX2, currentY, paintTextBold)
            canvas.drawText("${String.format(Locale.US, "%.1f", result.correctedOMC ?: 0f)} %", valueX2, currentY, paintTextNormal)
        } else {
            canvas.drawText(context.getString(R.string.rep_mdd_target_95) + ":", labelX, currentY, paintTextBold)
            canvas.drawText("${String.format(Locale.US, "%.3f", result.maxDryDensity * 0.95f)} g/cm³", valueX, currentY, paintTextNormal)

            val moldVol = report.parameters.moldVolume.toDoubleOrNull() ?: 0.0
            canvas.drawText(context.getString(R.string.rep_mold_volume) + ":", labelX2, currentY, paintTextBold)
            canvas.drawText("${String.format(Locale.US, "%.1f", moldVol)} cm³", valueX2, currentY, paintTextNormal)
        }

        currentY += 20f

        // Row 3: Setup Info
        canvas.drawText(context.getString(R.string.rep_compaction_method) + ":", labelX, currentY, paintTextBold)
        canvas.drawText(report.parameters.compactionMethod.name.replace("_", " "), valueX, currentY, paintTextNormal)

        canvas.drawText(context.getString(R.string.rep_mold_type) + ":", labelX2, currentY, paintTextBold)
        canvas.drawText(report.parameters.moldType.name.replace("_", " "), valueX2, currentY, paintTextNormal)

        currentY += 20f

        // Row 4: Oversize Info
        if (result.isCorrectionApplied) {
            canvas.drawText(context.getString(R.string.rep_oversize_percentage) + ":", labelX, currentY, paintTextBold)
            canvas.drawText("${report.parameters.oversizePercentage} %", valueX, currentY, paintTextNormal)

            canvas.drawText(context.getString(R.string.rep_oversize_gs) + ":", labelX2, currentY, paintTextBold)
            canvas.drawText(report.parameters.oversizeGs, valueX2, currentY, paintTextNormal)
        }
    }

    private fun drawProctorChart(canvas: Canvas, topY: Float, width: Float, report: ProctorReport) {
        val margin = 40f
        val isRtl = context.resources.configuration.layoutDirection == android.view.View.LAYOUT_DIRECTION_RTL
        val graphLeft = margin + 45f
        val graphRight = margin + width - 10f
        val graphBottom = topY + GRAPH_HEIGHT
        val graphTop = topY + 20f
        val graphWidth = graphRight - graphLeft
        val graphHeight = graphBottom - graphTop

        paintTextTitle.textAlign = Paint.Align.CENTER
        canvas.drawText(context.getString(R.string.proctor_title).uppercase() + " (ASTM D4718 / D1557)", margin + width / 2, topY + 10f, paintTextTitle)

        // Draw Frame
        val graphRect = RectF(graphLeft, graphTop, graphRight, graphBottom)
        canvas.drawRect(graphRect, paintLine)
        
        val points = report.result?.points ?: emptyList()
        val fittedPoints = report.result?.fittedCurvePoints ?: emptyList()
        
        if (points.isEmpty()) return

        // Calculate Bounds
        val minX = floor((fittedPoints.minOfOrNull { it.mc } ?: 5f).toDouble() - 2.0).coerceAtLeast(0.0)
        val maxX = ceil((fittedPoints.maxOfOrNull { it.mc } ?: 20f).toDouble() + 4.0)
        val minY = floor(((fittedPoints.minOfOrNull { it.dd } ?: 1.5f) - 0.1f) * 10) / 10.0
        val maxY = ceil(((fittedPoints.maxOfOrNull { it.dd } ?: 2.2f) + 0.1f) * 10) / 10.0
        
        val xRange = maxX - minX
        val yRange = maxY - minY
        
        // Draw Grid
        var cx = minX
        while (cx <= maxX + 0.001) {
            val xPos = graphLeft + ((cx - minX) / xRange * graphWidth).toFloat()
            canvas.drawLine(xPos, graphTop, xPos, graphBottom, paintGridMajor)
            paintTextSmall.textAlign = Paint.Align.CENTER
            canvas.drawText(cx.toInt().toString(), xPos, graphBottom + 12f, paintTextSmall)
            cx += 2.0
        }
        
        var cy = minY
        while (cy <= maxY + 0.001) {
            val yPos = graphBottom - ((cy - minY) / yRange * graphHeight).toFloat()
            canvas.drawLine(graphLeft, yPos, graphRight, yPos, paintGridMajor)
            paintTextSmall.textAlign = if (isRtl) Paint.Align.LEFT else Paint.Align.RIGHT
            val labelX = if (isRtl) graphRight + 5f else graphLeft - 5f
            canvas.drawText(String.format(Locale.US, "%.2f", cy), labelX, yPos + 3f, paintTextSmall)
            cy += 0.1
        }
        
        // Axis Titles
        paintTextNormal.textAlign = Paint.Align.CENTER
        canvas.drawText(context.getString(R.string.proctor_moisture_content_percent).replace(" (%%)", " (%)"), graphLeft + graphWidth/2, graphBottom + 28f, paintTextNormal)

        canvas.save()
        val rotationAngle = if (isRtl) 90f else -90f
        val axisTitleX = if (isRtl) graphRight + 35f else graphLeft - 35f
        canvas.rotate(rotationAngle, axisTitleX, graphTop + graphHeight/2)
        canvas.drawText(context.getString(R.string.dry_density) + " (g/cm³)", axisTitleX, graphTop + graphHeight/2, paintTextNormal)
        canvas.restore()

        // Draw Curves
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
        val isRtl = context.resources.configuration.layoutDirection == android.view.View.LAYOUT_DIRECTION_RTL

        val colWidths = floatArrayOf(0.12f, 0.28f, 0.2f, 0.2f, 0.2f)
        val colX = FloatArray(colWidths.size + 1)
        colX[0] = startX
        for (i in colWidths.indices) {
            colX[i + 1] = colX[i] + (width * colWidths[i])
        }

        val headerLabels = listOf(
            context.getString(R.string.rep_pt_no),
            context.getString(R.string.rep_wet_mass_mold),
            context.getString(R.string.rep_moisture_pct),
            context.getString(R.string.rep_wet_density_unit),
            context.getString(R.string.rep_dry_density_unit)
        )

        val rtlHeaderLabels = if (isRtl) headerLabels.reversed() else headerLabels

        // Header
        val headerRect = RectF(startX, y, startX + width, y + TABLE_HEADER_HEIGHT)
        val paintHeaderBg = Paint().apply { color = Color.parseColor("#8D6E63"); style = Paint.Style.FILL } // Branded Brown
        canvas.drawRect(headerRect, paintHeaderBg)
        canvas.drawRect(headerRect, paintLine)

        paintTextBold.textAlign = Paint.Align.CENTER
        paintTextBold.color = Color.WHITE
        for (i in rtlHeaderLabels.indices) {
            val cellX = colX[i] + (colX[i + 1] - colX[i]) / 2
            canvas.drawText(rtlHeaderLabels[i], cellX, y + 17f, paintTextBold)
            if (i > 0) canvas.drawLine(colX[i], y, colX[i], y + TABLE_HEADER_HEIGHT, paintLine)
        }
        y += TABLE_HEADER_HEIGHT
        paintTextBold.color = Color.BLACK
        
        val points = report.result?.points ?: emptyList()
        val moldWeight = report.parameters.moldWeight.toDoubleOrNull() ?: 0.0
        val moldVolume = report.parameters.moldVolume.toDoubleOrNull() ?: 0.0

        paintTextNormal.textAlign = Paint.Align.CENTER
        points.forEachIndexed { index, point ->
            val rowRect = RectF(startX, y, startX + width, y + TABLE_ROW_HEIGHT)
            if (index % 2 == 1) canvas.drawRect(rowRect, paintTableFillOdd)

            val totalWeight = if(moldVolume > 0) (point.wetDensity * moldVolume) + moldWeight else 0.0
            
            val rowData = listOf(
                (index + 1).toString(),
                String.format(Locale.US, "%.1f", totalWeight),
                String.format(Locale.US, "%.1f", point.moistureContent),
                String.format(Locale.US, "%.3f", point.wetDensity),
                String.format(Locale.US, "%.3f", point.dryDensity)
            )
            
            val rtlRowData = if (isRtl) rowData.reversed() else rowData

            for (i in rtlRowData.indices) {
                drawCellText(canvas, rtlRowData[i], colX[i], colX[i+1], y)
                if (i > 0) canvas.drawLine(colX[i], y, colX[i], y + TABLE_ROW_HEIGHT, paintLine)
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
