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
import com.example.soillab.sieveanalysis.Sieve
import com.example.soillab.sieveanalysis.SieveAnalysisReport
import com.example.soillab.data.SampleType
import com.example.soillab.sieveanalysis.SieveSpecification
import java.util.Locale
import kotlin.math.abs
import kotlin.math.log10

class SieveReportRenderer(private val context: Context) {

    // --- Configuration ---
    private val tableHeaderHeight = 28f
    private val tableRowHeight = 22f
    private val graphHeight = 280f
    private val summaryBoxHeight = 220f 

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
        color = "#EAEAEA".toColorInt()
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
        color = "#F9F9F9".toColorInt()
        style = Paint.Style.FILL
    }

    private val paintBoxBg = Paint().apply {
        color = "#F0F4F8".toColorInt()
        style = Paint.Style.FILL
    }

    fun renderPageOne(canvas: Canvas, startY: Float, width: Float, reportData: SieveAnalysisReport, spec: SieveSpecification?) {
        var currentY = startY
        val margin = 40f

        paintTextBold.textAlign = Paint.Align.LEFT
        canvas.drawText(context.getString(R.string.rep_sieve_total_weight, reportData.parameters.initialWeight), margin, currentY + 10f, paintTextBold)

        val typeStr = if (reportData.parameters.sampleType == SampleType.SOIL) context.getString(R.string.rep_sieve_soil) else context.getString(R.string.rep_sieve_aggregate)
        paintTextNormal.textAlign = Paint.Align.RIGHT
        canvas.drawText("${context.getString(R.string.rep_sieve_sample_type)} $typeStr", margin + width, currentY + 10f, paintTextNormal)

        currentY += 25f

        val sievesToRender = reportData.result?.sieves ?: reportData.sieves
        drawResultsTable(canvas, currentY, width, sievesToRender, reportData, spec)
    }

    fun renderPageTwo(canvas: Canvas, startY: Float, width: Float, reportData: SieveAnalysisReport, spec: SieveSpecification?) {
        drawGradationCurve(canvas, startY, width, reportData.result?.sieves ?: reportData.sieves, spec)
        val nextY = startY + graphHeight + 50f
        drawClassificationSummaryBox(canvas, nextY, width, reportData)
    }

    private fun drawResultsTable(canvas: Canvas, startY: Float, width: Float, data: List<Sieve>, reportData: SieveAnalysisReport, spec: SieveSpecification?): Float {
        var y = startY
        val margin = 40f
        val startX = margin

        // ASTM Standard Columns: Size, Designation, Indiv. Retained, Cumul. Retained, % Passing, Spec.
        val colWidths = floatArrayOf(0.12f, 0.12f, 0.16f, 0.16f, 0.16f, 0.28f)
        val colX = FloatArray(colWidths.size + 1)
        colX[0] = startX
        for (i in colWidths.indices) {
            colX[i + 1] = colX[i] + (width * colWidths[i])
        }

        val headerLabels = arrayOf(
            context.getString(R.string.rep_sieve_col_size),
            context.getString(R.string.rep_sieve_col_designation),
            "Indiv. (g)", // Simplified local string for brevity in code
            "Cumul. (g)",
            context.getString(R.string.rep_sieve_col_pct_passing),
            context.getString(R.string.rep_sieve_col_spec)
        )

        val headerRect = RectF(startX, y, startX + width, y + tableHeaderHeight)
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
        data.forEachIndexed { index, sieve ->
            val rowRect = RectF(startX, y, startX + width, y + tableRowHeight)
            if (index % 2 == 1) canvas.drawRect(rowRect, paintTableFillOdd)

            val sizeStr = if (sieve.isPan) "-" else String.format(Locale.US, "%.2f", sieve.sizeMm)
            drawCellText(canvas, sizeStr, colX[0], colX[1], y)
            drawCellText(canvas, sieve.name, colX[1], colX[2], y)
            
            // Individual Retained Calculation (if not already calculated)
            val indivRet = if (reportData.parameters.weighingMethod == com.example.soillab.sieveanalysis.WeighingMethod.INDIVIDUAL) 
                sieve.getRetainedDouble() 
            else {
                // Calculate from cumulative list
                val prevSieve = if (index > 0) data[index - 1] else null
                sieve.cumulativeRetained - (prevSieve?.cumulativeRetained ?: 0.0)
            }
            
            drawCellText(canvas, String.format(Locale.US, "%.1f", indivRet), colX[2], colX[3], y)
            drawCellText(canvas, String.format(Locale.US, "%.1f", sieve.cumulativeRetained), colX[3], colX[4], y)

            val pctPassStr = if (sieve.isPan) "-" else String.format(Locale.US, "%.1f", sieve.percentPassing)
            val oldTypeface = paintTextNormal.typeface
            paintTextNormal.typeface = Typeface.DEFAULT_BOLD
            drawCellText(canvas, pctPassStr, colX[4], colX[5], y)
            paintTextNormal.typeface = oldTypeface

            var specStr = "-"
            if (!sieve.isPan && spec != null) {
                val limit = spec.limits.find { abs(it.sizeMm - sieve.sizeMm) < 0.0001 }
                if (limit != null) {
                    specStr = "${limit.minPassing.toInt()}-${limit.maxPassing.toInt()}"
                }
            }
            drawCellText(canvas, specStr, colX[5], colX[6], y)

            for (i in 1 until colX.size - 1) {
                canvas.drawLine(colX[i], y, colX[i], y + tableRowHeight, paintLine)
            }
            canvas.drawRect(rowRect, paintLine)
            y += tableRowHeight
        }
        
        // Add Summary Info after table (Total, Wash Loss)
        y += 10f
        paintTextBold.textAlign = Paint.Align.LEFT
        canvas.drawText("Total Weight of Dry Sample: ${reportData.parameters.initialWeight} g", margin, y + 15f, paintTextBold)
        
        if (reportData.parameters.isWashed) {
             val washLossG = reportData.result?.washLoss ?: 0.0
             val initial = reportData.parameters.initialWeight.toDoubleOrNull() ?: 0.0
             val washLossPct = if (initial > 0) (washLossG / initial) * 100.0 else 0.0
             
             val washLossText = "Wash Loss (Material < #200): ${String.format(Locale.US, "%.1f", washLossG)} g (${String.format(Locale.US, "%.2f", washLossPct)} %)"
             canvas.drawText(washLossText, margin, y + 35f, paintTextNormal)
             y += 20f
        }

        return y + 30f
    }

    private fun drawCellText(canvas: Canvas, text: String, xStart: Float, xEnd: Float, yStart: Float) {
        val x = xStart + (xEnd - xStart) / 2
        val y = yStart + 15f
        canvas.drawText(text, x, y, paintTextNormal)
    }

    private fun drawGradationCurve(canvas: Canvas, topY: Float, width: Float, data: List<Sieve>, spec: SieveSpecification?) {
        val margin = 40f
        val graphLeft = margin + 35f
        val graphRight = margin + width - 10f
        val graphBottom = topY + graphHeight
        val graphTop = topY + 25f

        paintTextTitle.textAlign = Paint.Align.CENTER
        canvas.drawText(context.getString(R.string.rep_sieve_distribution_curve), margin + width / 2, topY + 12f, paintTextTitle)

        val graphRect = RectF(graphLeft, graphTop, graphRight, graphBottom)
        canvas.drawRect(graphRect, paintLine)

        val xMin = 0.01
        val xMax = 100.0
        val logMax = log10(xMax)
        val logMin = log10(xMin)
        val logRange = logMax - logMin
        val graphWidth = graphRight - graphLeft

        // Major X-axis grids and labels (Sieve Designations as primary labels)
        val sieveLabels = mapOf(
            75.0 to "3\"", 50.0 to "2\"", 37.5 to "1.5\"", 25.0 to "1\"", 19.0 to "3/4\"", 
            12.5 to "1/2\"", 9.5 to "3/8\"", 4.75 to "No.4", 2.0 to "No.10", 
            0.425 to "No.40", 0.075 to "No.200"
        )

        var currentVal = xMin
        while (currentVal <= xMax * 1.01) {
            val xPos = getXPos(currentVal, graphLeft, graphWidth, logMax, logRange)
            canvas.drawLine(xPos, graphTop, xPos, graphBottom, paintGridMajor)
            
            // Primary Labels: Use Designation if available, otherwise numeric (for decades)
            val sieveName = sieveLabels.keys.find { abs(it - currentVal) < currentVal * 0.05 }?.let { sieveLabels[it] }
            val label = sieveName ?: (if (currentVal >= 1) currentVal.toInt().toString() else currentVal.toString())
            
            if (sieveName != null || currentVal == 0.01 || currentVal == 0.1 || currentVal == 1.0 || currentVal == 10.0 || currentVal == 100.0) {
                 canvas.withRotation(-45f, xPos, graphBottom + 15f) {
                     canvas.drawText(label, xPos, graphBottom + 15f, paintTextSmall.apply { textAlign = Paint.Align.RIGHT; textSize = 7.5f })
                 }
            }
            currentVal *= 10.0
        }

        // Additional Sieve Markings (Non-decade major sieves)
        sieveLabels.forEach { (size, name) ->
            if (size in xMin..xMax && size !in listOf(0.01, 0.1, 1.0, 10.0, 100.0)) {
                val xPos = getXPos(size, graphLeft, graphWidth, logMax, logRange)
                canvas.drawLine(xPos, graphTop, xPos, graphBottom, paintGridMajor)
                canvas.withRotation(-45f, xPos, graphBottom + 15f) {
                    canvas.drawText(name, xPos, graphBottom + 15f, paintTextSmall.apply { textAlign = Paint.Align.RIGHT; textSize = 7.5f })
                }
            }
        }

        currentVal = xMin
        while (currentVal <= xMax) {
            val base = currentVal
            for (i in 2..9) {
                val value = base * i
                if (value > xMax) break
                val xPos = getXPos(value, graphLeft, graphWidth, logMax, logRange)
                canvas.drawLine(xPos, graphTop, xPos, graphBottom, paintGridMinor)
            }
            currentVal *= 10.0
        }

        val graphHeightF = graphBottom - graphTop
        for (i in 0..10) {
            val value = i * 10
            val yPos = graphBottom - (value.toFloat() / 100f * graphHeightF)
            canvas.drawLine(graphLeft, yPos, graphRight, yPos, paintGridMajor)
            
            paintTextSmall.textAlign = Paint.Align.RIGHT
            canvas.drawText(value.toString(), graphLeft - 5f, yPos + 3f, paintTextSmall.apply { textSize = 8f })
        }

        paintTextNormal.textAlign = Paint.Align.CENTER
        canvas.drawText("Sieve Designation (log scale)", graphLeft + graphWidth/2, graphBottom + 35f, paintTextNormal)

        canvas.withRotation(-90f, graphLeft - 28f, graphTop + graphHeightF / 2) {
            canvas.drawText(context.getString(R.string.rep_hydro_percent_passing), graphLeft - 28f, graphTop + graphHeightF / 2, paintTextNormal)
        }

        // Draw Specification Envelope
        spec?.let { s ->
            val pathMin = Path()
            val pathMax = Path()
            var first = true
            val sortedLimits = s.limits.sortedByDescending { it.sizeMm }
            
            val paintSpec = Paint().apply {
                color = "#4CAF50".toColorInt() // Engineering Green
                strokeWidth = 1f
                style = Paint.Style.STROKE
                pathEffect = DashPathEffect(floatArrayOf(5f, 5f), 0f)
                isAntiAlias = true
            }

            for (limit in sortedLimits) {
                if (limit.sizeMm !in xMin..xMax) continue
                val x = getXPos(limit.sizeMm, graphLeft, graphWidth, logMax, logRange)
                val yMin = graphBottom - (limit.minPassing.toFloat() / 100f * graphHeightF)
                val yMax = graphBottom - (limit.maxPassing.toFloat() / 100f * graphHeightF)
                
                if (first) {
                    pathMin.moveTo(x, yMin)
                    pathMax.moveTo(x, yMax)
                    first = false
                } else {
                    pathMin.lineTo(x, yMin)
                    pathMax.lineTo(x, yMax)
                }
            }
            canvas.drawPath(pathMin, paintSpec)
            canvas.drawPath(pathMax, paintSpec)
            
            // Optional: Label the spec lines
            paintTextSmall.color = Color.parseColor("#2E7D32")
            paintTextSmall.textAlign = Paint.Align.LEFT
            canvas.drawText("Spec. Limits", graphRight - 60f, graphTop + 15f, paintTextSmall)
        }

        if (data.isEmpty()) return
        val path = Path()
        var firstPoint = true
        val sortedData = data.filter { it.sizeMm > 0 }.sortedByDescending { it.sizeMm }

        for (sieve in sortedData) {
            if (sieve.sizeMm !in xMin..xMax) continue

            val x = getXPos(sieve.sizeMm, graphLeft, graphWidth, logMax, logRange)
            val y = graphBottom - (sieve.percentPassing.toFloat() / 100f * graphHeightF)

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
        
        val boxRect = RectF(margin, y, margin + width, y + summaryBoxHeight)
        canvas.drawRect(boxRect, paintBoxBg)
        canvas.drawRect(boxRect, paintLine)

        var currentY = y + 20f
        paintTextTitle.textAlign = Paint.Align.LEFT
        canvas.drawText(context.getString(R.string.rep_sieve_summary_title), margin + 15f, currentY, paintTextTitle)
        
        currentY += 25f
        val col1 = margin + 15f
        val col2 = margin + width * 0.35f
        val col3 = margin + width * 0.70f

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
        canvas.drawText("${context.getString(R.string.rep_sieve_gravel)} ${String.format(Locale.US, "%.1f", result.percentGravel)}%", col1, currentY, paintTextNormal)
        canvas.drawText("${context.getString(R.string.rep_sieve_sand)} ${String.format(Locale.US, "%.1f", result.percentSand)}%", col2, currentY, paintTextNormal)
        canvas.drawText("${context.getString(R.string.rep_sieve_fines)} ${String.format(Locale.US, "%.1f", result.percentFines)}%", col3, currentY, paintTextNormal)

        if (result.classification != null) {
            currentY += 30f
            val uscs = result.classification.uscs
            val aashto = result.classification.aashto
            
            canvas.drawText(context.getString(R.string.rep_sieve_uscs_class), col1, currentY, paintTextBold)
            canvas.drawText(uscs.groupSymbol, col1 + 130f, currentY, paintTextBold) 
            
            currentY += 15f
            canvas.drawText(uscs.groupName, col1, currentY, paintTextNormal) 
            
            currentY += 25f
            canvas.drawText(context.getString(R.string.rep_sieve_aashto_class), col1, currentY, paintTextBold)
            val giText = "(${result.classification.aashto.groupIndex.toInt()})"
            canvas.drawText("${aashto.groupName} $giText - ${aashto.descriptionFallback}", col1 + 130f, currentY, paintTextNormal)
            
            if (report.parameters.sampleType == SampleType.SOIL && report.parameters.liquidLimit.isNotEmpty()) {
                currentY += 25f
                val paintAtterberg = Paint(paintTextNormal).apply { textSize = 9f; textAlign = Paint.Align.LEFT }
                canvas.drawText("${context.getString(R.string.rep_sieve_atterberg_limits)}  LL: ${report.parameters.liquidLimit}%   PL: ${report.parameters.plasticLimit}%   PI: ${String.format(Locale.US, "%.1f", report.parameters.getPI())}%", col1, currentY, paintAtterberg)
            }
        }
    }

    private fun formatD(valDouble: Double?): String {
        return if (valDouble != null) String.format(Locale.US, "%.3f", valDouble) else "-"
    }

    private fun getXPos(value: Double, left: Float, width: Float, logMax: Double, logRange: Double): Float {
        val logVal = log10(value.coerceAtLeast(0.0001))
        val ratio = (logMax - logVal) / logRange
        return (left + (ratio * width)).toFloat()
    }
}
