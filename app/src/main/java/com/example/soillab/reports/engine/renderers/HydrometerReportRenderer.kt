package com.example.soillab.reports.engine.renderers

import android.content.Context
import android.graphics.*
import androidx.core.graphics.toColorInt
import androidx.core.graphics.withRotation
import com.example.soillab.R
import com.example.soillab.hydrometer.HydrometerReport
import com.example.soillab.data.HydrometerResultPoint
import java.util.*
import kotlin.math.log10

class HydrometerReportRenderer(private val context: Context) {

    private val tableHeaderHeight = 28f
    private val tableRowHeight = 22f
    private val graphHeight = 320f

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
        color = "#006400".toColorInt() // Dark Green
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
        color = "#F9F9F9".toColorInt()
        style = Paint.Style.FILL
    }

    fun renderPageOne(canvas: Canvas, startY: Float, width: Float, reportData: HydrometerReport) {
        var currentY = startY + 20f
        val margin = 40f
        
        // --- Test Parameters Tables (Two columns layout) ---
        val gap = 20f
        val boxWidth = (width - gap) / 2
        
        drawParameterBox(canvas, margin, currentY, boxWidth, context.getString(R.string.rep_hydro_test_params), listOf(
            context.getString(R.string.rep_hydro_type) to reportData.hydrometerType.name,
            context.getString(R.string.rep_hydro_mass_dry) to String.format(Locale.US, "%.2f", reportData.soilWeight),
            context.getString(R.string.rep_hydro_gs) to String.format(Locale.US, "%.2f", reportData.specificGravity),
            context.getString(R.string.rep_hydro_calib_temp) to String.format(Locale.US, "%.1f", reportData.testTemperature)
        ))
        
        drawParameterBox(canvas, margin + boxWidth + gap, currentY, boxWidth, context.getString(R.string.rep_hydro_corr_factors), listOf(
            context.getString(R.string.rep_hydro_zero_corr) to String.format(Locale.US, "%.2f", reportData.zeroCorrection),
            context.getString(R.string.rep_hydro_meniscus_corr) to String.format(Locale.US, "%.2f", reportData.meniscusCorrection),
            context.getString(R.string.rep_hydro_dispersing) to String.format(Locale.US, "%.2f", reportData.dispersingAgentCorrection),
            context.getString(R.string.rep_hydro_hygroscopic) to "N/A"
        ))

        currentY += 140f // Ensure enough space below the boxes
        
        // --- Results Table ---
        reportData.result?.let {
            drawResultsTable(canvas, currentY, width, it.resultPoints)
        }
    }

    fun renderPageTwo(canvas: Canvas, startY: Float, width: Float, reportData: HydrometerReport) {
        reportData.result?.let {
             drawGradationCurve(canvas, startY, width, it.resultPoints)
        }
    }

    private fun drawParameterBox(canvas: Canvas, x: Float, y: Float, width: Float, title: String, params: List<Pair<String, String>>) {
        val boxRect = RectF(x, y, x + width, y + 100)
        canvas.drawRect(boxRect, paintLine)

        paintTextBold.textAlign = Paint.Align.CENTER
        canvas.drawText(title, x + width / 2, y + 15f, paintTextBold)
        canvas.drawLine(x, y + 22f, x + width, y + 22f, paintLine)

        var currentY = y + 25f
        paintTextNormal.textAlign = Paint.Align.LEFT
        paintTextBold.textAlign = Paint.Align.LEFT
        params.forEach { (label, value) ->
            canvas.drawText(label, x + 8, currentY + 12f, paintTextNormal)
            canvas.drawText(value, x + width / 2, currentY + 12f, paintTextBold)
            currentY += 18f
        }
    }

    private fun drawResultsTable(canvas: Canvas, startY: Float, width: Float, data: List<HydrometerResultPoint>) {
        var y = startY
        val margin = 40f

        val colWidths = floatArrayOf(0.12f, 0.12f, 0.14f, 0.14f, 0.15f, 0.15f, 0.18f)
        val colX = FloatArray(colWidths.size + 1)
        colX[0] = margin
        for (i in colWidths.indices) {
            colX[i + 1] = colX[i] + (width * colWidths[i])
        }

        val headerLabels = arrayOf(
            context.getString(R.string.rep_hydro_time_min_col),
            context.getString(R.string.rep_hydro_reading_col),
            context.getString(R.string.rep_hydro_corr_read_col),
            context.getString(R.string.rep_hydro_eff_depth_col),
            context.getString(R.string.rep_hydro_k_col),
            context.getString(R.string.rep_hydro_diameter_col),
            context.getString(R.string.rep_hydro_percent_finer_col)
        )

        val headerRect = RectF(margin, y, margin + width, y + tableHeaderHeight)
        val paintHeaderBg = Paint().apply { color = "#E0E0E0".toColorInt(); style = Paint.Style.FILL }
        canvas.drawRect(headerRect, paintHeaderBg)
        canvas.drawRect(headerRect, paintLine)

        paintTextBold.textAlign = Paint.Align.CENTER
        for (i in headerLabels.indices) {
            val cellX = colX[i] + (colX[i + 1] - colX[i]) / 2
            canvas.drawText(headerLabels[i], cellX, y + 18f, paintTextBold)
            if (i > 0) canvas.drawLine(colX[i], y, colX[i], y + tableHeaderHeight, paintLine)
        }
        y += tableHeaderHeight

        paintTextNormal.textAlign = Paint.Align.CENTER
        data.forEachIndexed { index, point ->
            val rowRect = RectF(margin, y, margin + width, y + tableRowHeight)
            if (index % 2 == 1) canvas.drawRect(rowRect, paintTableFillOdd)

            drawCellText(canvas, point.reading.elapsedTime, colX[0], colX[1], y)
            drawCellText(canvas, point.reading.hydrometerReading, colX[1], colX[2], y)
            drawCellText(canvas, String.format(Locale.US, "%.1f", point.correctedReading), colX[2], colX[3], y)
            drawCellText(canvas, String.format(Locale.US, "%.1f", point.effectiveDepth), colX[3], colX[4], y)
            drawCellText(canvas, String.format(Locale.US, "%.4f", point.K), colX[4], colX[5], y)
            drawCellText(canvas, String.format(Locale.US, "%.4f", point.particleDiameter), colX[5], colX[6], y)
            
            val oldTypeface = paintTextNormal.typeface
            paintTextNormal.typeface = Typeface.DEFAULT_BOLD
            drawCellText(canvas, String.format(Locale.US, "%.1f", point.percentFiner), colX[6], colX[7], y)
            paintTextNormal.typeface = oldTypeface
            
            for (i in 1 until colX.size - 1) {
                canvas.drawLine(colX[i], y, colX[i], y + tableRowHeight, paintLine)
            }
            canvas.drawRect(rowRect, paintLine)
            y += tableRowHeight
        }
    }
    
    private fun drawCellText(canvas: Canvas, text: String, xStart: Float, xEnd: Float, yStart: Float) {
        val x = xStart + (xEnd - xStart) / 2
        val y = yStart + 15f
        canvas.drawText(text, x, y, paintTextNormal)
    }

    private fun drawGradationCurve(canvas: Canvas, topY: Float, width: Float, data: List<HydrometerResultPoint>) {
        val margin = 40f
        val graphLeft = margin + 35f
        val graphRight = margin + width - 10f
        val graphBottom = topY + graphHeight
        val graphTop = topY + 25f

        paintTextTitle.textAlign = Paint.Align.CENTER
        canvas.drawText(context.getString(R.string.rep_hydro_distribution_curve), margin + width / 2, topY + 12f, paintTextTitle)

        val graphRect = RectF(graphLeft, graphTop, graphRight, graphBottom)
        canvas.drawRect(graphRect, paintLine)

        val xMin = 0.001
        val xMax = 0.1
        val logMax = log10(xMax)
        val logMin = log10(xMin)
        val logRange = logMax - logMin
        val graphWidth = graphRight - graphLeft

        // --- X-Axis (Logarithmic) ---
        var currentVal = xMin
        while (currentVal <= xMax * 1.01) {
            val xPos = getXPos(currentVal, graphLeft, graphWidth, logMax, logRange)
            canvas.drawLine(xPos, graphTop, xPos, graphBottom, paintGridMajor)
            val label = String.format(Locale.US, "%.3f", currentVal)
            canvas.drawText(label, xPos, graphBottom + 12f, paintTextSmall)
            currentVal *= 10.0
        }
        
        // --- Y-Axis (Linear) ---
        val graphHeightF = graphBottom - graphTop
        for (i in 0..10) {
            val value = i * 10
            val yPos = graphBottom - (value.toFloat() / 100f * graphHeightF)
            canvas.drawLine(graphLeft, yPos, graphRight, yPos, paintGridMajor)
            
            paintTextSmall.textAlign = Paint.Align.RIGHT
            canvas.drawText(value.toString(), graphLeft - 5f, yPos + 3f, paintTextSmall)
        }

        // --- Axis Labels ---
        paintTextNormal.textAlign = Paint.Align.CENTER
        canvas.drawText(context.getString(R.string.rep_hydro_particle_size), graphLeft + graphWidth/2, graphBottom + 28f, paintTextNormal)

        canvas.withRotation(-90f, graphLeft - 28f, graphTop + graphHeightF / 2) {
            canvas.drawText(context.getString(R.string.rep_hydro_percent_passing), graphLeft - 28f, graphTop + graphHeightF / 2, paintTextNormal)
        }

        // --- Plot Data ---
        if (data.isEmpty()) return
        val path = Path()
        var firstPoint = true
        val sortedData = data.filter { it.particleDiameter > 0 }.sortedByDescending { it.particleDiameter }

        for (point in sortedData) {
            if (point.particleDiameter !in xMin..xMax) continue

            val x = getXPos(point.particleDiameter, graphLeft, graphWidth, logMax, logRange)
            val y = graphBottom - (point.percentFiner.toFloat() / 100f * graphHeightF)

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
    
    private fun getXPos(value: Double, left: Float, width: Float, logMax: Double, logRange: Double): Float {
        val logVal = log10(value.coerceAtLeast(0.00001))
        val ratio = (logMax - logVal) / logRange
        return (left + (ratio * width)).toFloat()
    }
}
