package com.example.soillab.reports.engine.renderers

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import com.example.soillab.reports.engine.ReportStyle
import com.example.soillab.reports.engine.ReportStyle.PAGE_WIDTH
import com.example.soillab.sieveanalysis.SampleType
import com.example.soillab.sieveanalysis.SieveAnalysisReport
import com.example.soillab.sieveanalysis.SieveSpecification
import kotlin.math.log10
import kotlin.math.pow

class SieveReportRenderer(private val context: Context) {

    fun draw(canvas: Canvas, report: SieveAnalysisReport, spec: SieveSpecification?) {
        var yPos = ReportStyle.MARGIN

        // 1. Title & Header Block
        yPos = drawHeaderBlock(canvas, report, yPos)

        // 2. Graph (Semi-Logarithmic)
        yPos += 20f
        val graphHeight = 300f
        val graphRect = RectF(
            ReportStyle.MARGIN + 35f, // Space for Y labels
            yPos,
            PAGE_WIDTH.toFloat() - ReportStyle.MARGIN - 10f,
            yPos + graphHeight
        )
        drawSieveGraph(canvas, graphRect, report, spec)
        yPos += graphHeight + 35f // Space for X labels and legend

        // 3. Results Summary (Fractions & Classification)
        yPos = drawResultsSummary(canvas, report, yPos)

        // 4. Data Table
        yPos += 20f
        drawDataTable(canvas, report, spec, yPos)

        // 5. Footer (Signatures)
        drawFooter(canvas)
    }

    private fun drawHeaderBlock(canvas: Canvas, report: SieveAnalysisReport, startY: Float): Float {
        var y = startY

        // Main Title
        canvas.drawText("PARTICLE SIZE DISTRIBUTION REPORT", (PAGE_WIDTH / 2).toFloat(), y + 10, ReportStyle.titlePaint)
        y += 35f

        // Info Box
        val boxHeight = 70f
        val boxRect = RectF(ReportStyle.MARGIN, y, PAGE_WIDTH.toFloat() - ReportStyle.MARGIN, y + boxHeight)
        canvas.drawRect(boxRect, ReportStyle.borderPaint)

        // Draw Grid Lines inside Box
        val midX = boxRect.centerX()
        val rowHeight = boxHeight / 3
        canvas.drawLine(midX, boxRect.top, midX, boxRect.bottom, ReportStyle.borderPaint) // Vertical split
        canvas.drawLine(boxRect.left, boxRect.top + rowHeight, boxRect.right, boxRect.top + rowHeight, ReportStyle.borderPaint) // Row 1 line
        canvas.drawLine(boxRect.left, boxRect.top + 2 * rowHeight, boxRect.right, boxRect.top + 2 * rowHeight, ReportStyle.borderPaint) // Row 2 line

        // Fill Data
        val pLabel = ReportStyle.labelPaint
        val pValue = ReportStyle.valuePaint
        val pad = 5f

        // -- Column 1 --
        // Row 1
        drawLabelValue(canvas, "Project:", report.boreholeId, boxRect.left + pad, boxRect.top + pad + 8, pLabel, pValue)
        // Row 2
        drawLabelValue(canvas, "Borehole No:", report.testInfo.boreholeNo, boxRect.left + pad, boxRect.top + rowHeight + pad + 8, pLabel, pValue)
        // Row 3
        drawLabelValue(canvas, "Sample No:", report.testInfo.sampleNo, boxRect.left + pad, boxRect.top + 2 * rowHeight + pad + 8, pLabel, pValue)

        // -- Column 2 --
        // Row 1
        val dateStr = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.US).format(report.testInfo.testDate)
        drawLabelValue(canvas, "Date:", dateStr, midX + pad, boxRect.top + pad + 8, pLabel, pValue)
        // Row 2
        drawLabelValue(canvas, "Depth:", "${report.testInfo.depth} m", midX + pad, boxRect.top + rowHeight + pad + 8, pLabel, pValue)
        // Row 3
        val typeStr = if (report.parameters.sampleType == SampleType.SOIL) "Soil Investigation" else "Aggregate Quality Control"
        drawLabelValue(canvas, "Test Type:", typeStr, midX + pad, boxRect.top + 2 * rowHeight + pad + 8, pLabel, pValue)

        return y + boxHeight
    }

    private fun drawLabelValue(c: Canvas, label: String, value: String, x: Float, y: Float, pLbl: Paint, pVal: Paint) {
        c.drawText(label, x, y, pLbl)
        c.drawText(value, x + 60f, y, pVal) // Offset value
    }

    private fun drawSieveGraph(canvas: Canvas, rect: RectF, report: SieveAnalysisReport, spec: SieveSpecification?) {
        // Background & Grid
        canvas.drawRect(rect, ReportStyle.graphBorderPaint)

        // Logarithmic Scale Logic (100 -> 0.01)
        val maxLog = log10(100.0) // 2
        val minLog = log10(0.01)  // -2
        val logRange = maxLog - minLog // 4.0

        fun getX(size: Double): Float {
            if (size <= 0.01) return rect.right
            if (size >= 100) return rect.left
            val logVal = log10(size)
            // Normalized 0..1 (1 at 100mm (left), 0 at 0.01mm (right))
            // fraction = (logVal - minLog) / logRange
            val fraction = (logVal - minLog) / logRange
            return rect.right - (fraction * rect.width()).toFloat()
        }

        // --- Grid Lines ---
        // Major: 100, 10, 1, 0.1, 0.01
        listOf(100.0, 10.0, 1.0, 0.1, 0.01).forEach { size ->
            val x = getX(size)
            canvas.drawLine(x, rect.top, x, rect.bottom, ReportStyle.borderPaint) // Solid for majors
            val label = if(size >= 1) "${size.toInt()}" else "$size"

            // 🟢 Fix: Access smallPaint correctly after updating ReportStyle
            val paint = Paint(ReportStyle.smallPaint).apply { textAlign = Paint.Align.CENTER }
            canvas.drawText(label, x, rect.bottom + 12f, paint)
        }
        // Minor: 2..9, 20..90
        val decades = listOf(0.01, 0.1, 1.0, 10.0)
        decades.forEach { dec ->
            for (i in 2..9) {
                val size = dec * i
                val x = getX(size)
                canvas.drawLine(x, rect.top, x, rect.bottom, ReportStyle.graphGridPaint)
            }
        }

        // Horizontal Grid (0, 10, ... 100)
        for (i in 0..100 step 10) {
            val y = rect.bottom - (i / 100f * rect.height())
            canvas.drawLine(rect.left, y, rect.right, y, if(i%50==0) ReportStyle.borderPaint else ReportStyle.graphGridPaint)
            // 🟢 Fix: Access smallPaint correctly
            val paint = Paint(ReportStyle.smallPaint).apply { textAlign = Paint.Align.RIGHT }
            canvas.drawText("$i", rect.left - 5f, y + 3f, paint)
        }

        // Axis Labels
        val axisPaint = Paint(ReportStyle.bodyPaint).apply { textAlign = Paint.Align.CENTER }
        canvas.drawText("Particle Size (mm)", rect.centerX(), rect.bottom + 25f, axisPaint)

        canvas.save()
        canvas.rotate(-90f, rect.left - 25f, rect.centerY())
        canvas.drawText("Percent Passing (%)", rect.left - 25f, rect.centerY(), axisPaint)
        canvas.restore()

        // --- Draw Specifications (Envelope) ---
        if (spec != null) {
            val pathMin = Path()
            val pathMax = Path()
            var startedMin = false
            var startedMax = false

            // Draw limits sorted by size descending (Left to Right on graph)
            spec.limits.sortedByDescending { it.sizeMm }.forEach { limit ->
                val x = getX(limit.sizeMm)
                val yMin = rect.bottom - (limit.minPassing.toFloat() / 100f * rect.height())
                val yMax = rect.bottom - (limit.maxPassing.toFloat() / 100f * rect.height())

                if (x in rect.left..rect.right) {
                    if (!startedMin) { pathMin.moveTo(x, yMin); startedMin = true } else pathMin.lineTo(x, yMin)
                    if (!startedMax) { pathMax.moveTo(x, yMax); startedMax = true } else pathMax.lineTo(x, yMax)
                }
            }
            canvas.drawPath(pathMin, ReportStyle.specLimitPaint)
            canvas.drawPath(pathMax, ReportStyle.specLimitPaint)

            // Legend for Specs
            canvas.drawLine(rect.right - 60f, rect.top + 20f, rect.right - 40f, rect.top + 20f, ReportStyle.specLimitPaint)
            // 🟢 Fix: Access smallPaint correctly
            val legendPaint = Paint(ReportStyle.smallPaint).apply { textAlign = Paint.Align.LEFT }
            canvas.drawText("Spec Limits", rect.right - 35f, rect.top + 23f, legendPaint)
        }

        // --- Draw Sample Curve ---
        val path = Path()
        var started = false
        val points = report.sieves
            .filter { it.sizeMm > 0 && it.retainedWeight.isNotEmpty() }
            .sortedByDescending { it.sizeMm }

        points.forEach { s ->
            val x = getX(s.sizeMm)
            val y = rect.bottom - (s.percentPassing.toFloat() / 100f * rect.height())

            if (x in rect.left..rect.right) {
                if (!started) { path.moveTo(x, y); started = true } else path.lineTo(x, y)
                // Draw Point
                canvas.drawCircle(x, y, 2.5f, Paint().apply { color = Color.BLUE; style = Paint.Style.FILL })
            }
        }
        canvas.drawPath(path, ReportStyle.curvePaint)
    }

    private fun drawResultsSummary(canvas: Canvas, report: SieveAnalysisReport, startY: Float): Float {
        var y = startY
        val res = report.result ?: return y

        // Fractions Bar
        val w = PAGE_WIDTH.toFloat() - 2 * ReportStyle.MARGIN
        val colW = w / 4

        // Header
        canvas.drawRect(ReportStyle.MARGIN, y, ReportStyle.MARGIN + w, y + 15f, ReportStyle.tableHeaderBgPaint)
        canvas.drawText("SUMMARY RESULTS", ReportStyle.MARGIN + 5f, y + 11f, ReportStyle.tableHeaderPaint.apply { textAlign = Paint.Align.LEFT })
        y += 15f

        // Content Box
        canvas.drawRect(ReportStyle.MARGIN, y, ReportStyle.MARGIN + w, y + 45f, ReportStyle.borderPaint)

        val pTitle = Paint(ReportStyle.labelPaint).apply { textAlign = Paint.Align.CENTER }
        val pVal = Paint(ReportStyle.valuePaint).apply { textAlign = Paint.Align.CENTER; textSize = 11f }

        // 1. Gravel
        var cx = ReportStyle.MARGIN + colW/2
        canvas.drawText("Gravel %", cx, y + 15f, pTitle)
        canvas.drawText("%.1f".format(res.percentGravel), cx, y + 35f, pVal)

        // 2. Sand
        cx += colW
        canvas.drawText("Sand %", cx, y + 15f, pTitle)
        canvas.drawText("%.1f".format(res.percentSand), cx, y + 35f, pVal)

        // 3. Fines
        cx += colW
        canvas.drawText("Fines %", cx, y + 15f, pTitle)
        canvas.drawText("%.1f".format(res.percentFines), cx, y + 35f, pVal)

        // 4. Classification / Status
        cx += colW
        if (report.parameters.sampleType == SampleType.SOIL) {
            canvas.drawText("USCS", cx, y + 15f, pTitle)
            canvas.drawText(res.classification?.uscs?.groupSymbol ?: "-", cx, y + 35f, pVal)
        } else {
            canvas.drawText("Status", cx, y + 15f, pTitle)
            val isPass = res.specCheck?.isPassing ?: true
            val statusTxt = if (isPass) "PASS" else "FAIL"
            val pStatus = Paint(pVal).apply { color = if (isPass) ReportStyle.COLOR_PASS else ReportStyle.COLOR_FAIL }
            canvas.drawText(statusTxt, cx, y + 35f, pStatus)
        }

        return y + 60f
    }

    private fun drawDataTable(canvas: Canvas, report: SieveAnalysisReport, spec: SieveSpecification?, startY: Float) {
        var y = startY
        val left = ReportStyle.MARGIN
        val right = PAGE_WIDTH.toFloat() - ReportStyle.MARGIN
        val width = right - left

        // Define Columns
        // Size | Ret Wt | Ret % | Pass % | [Spec Min-Max]
        val hasSpec = (report.parameters.sampleType == SampleType.AGGREGATE && spec != null)
        val colWidths = if (hasSpec)
            floatArrayOf(0.2f, 0.2f, 0.2f, 0.2f, 0.2f) // 5 cols
        else
            floatArrayOf(0.25f, 0.25f, 0.25f, 0.25f) // 4 cols

        // Header
        val rowHeight = 18f
        canvas.drawRect(left, y, right, y + rowHeight, ReportStyle.tableHeaderBgPaint)

        var cx = left
        val headers = if (hasSpec)
            listOf("Sieve (mm)", "Wt. Ret (g)", "% Retained", "% Passing", "Limits")
        else
            listOf("Sieve (mm)", "Wt. Ret (g)", "% Retained", "% Passing")

        headers.forEachIndexed { i, title ->
            val cw = width * colWidths[i]
            canvas.drawText(title, cx + cw/2, y + 12f, ReportStyle.tableHeaderPaint.apply { textAlign = Paint.Align.CENTER })
            cx += cw
        }
        y += rowHeight

        // Rows
        val pTxt = Paint(ReportStyle.bodyPaint).apply { textAlign = Paint.Align.CENTER }
        val pErr = Paint(pTxt).apply { color = Color.RED; isFakeBoldText = true }

        report.sieves.forEachIndexed { idx, s ->
            // Zebra Striping
            if (idx % 2 != 0) {
                canvas.drawRect(left, y, right, y + rowHeight, ReportStyle.rowOddPaint)
            }

            cx = left
            // 1. Size
            val cw0 = width * colWidths[0]
            canvas.drawText(s.name, cx + cw0/2, y + 12f, pTxt)
            cx += cw0

            // 2. Weight
            val cw1 = width * colWidths[1]
            canvas.drawText(s.retainedWeight, cx + cw1/2, y + 12f, pTxt)
            cx += cw1

            // 3. % Retained
            val cw2 = width * colWidths[2]
            canvas.drawText("%.1f".format(s.percentRetained), cx + cw2/2, y + 12f, pTxt)
            cx += cw2

            // 4. % Passing
            val cw3 = width * colWidths[3]
            var isFail = false
            var limitsTxt = "-"

            if (hasSpec && spec != null) {
                val limit = spec.limits.find { kotlin.math.abs(it.sizeMm - s.sizeMm) < 0.01 }
                if (limit != null) {
                    limitsTxt = "${limit.minPassing.toInt()}-${limit.maxPassing.toInt()}"
                    if (s.percentPassing < limit.minPassing || s.percentPassing > limit.maxPassing) isFail = true
                }
            }

            canvas.drawText("%.1f".format(s.percentPassing), cx + cw3/2, y + 12f, if (isFail) pErr else pTxt)
            cx += cw3

            // 5. Specs (if applicable)
            if (hasSpec) {
                val cw4 = width * colWidths[4]
                canvas.drawText(limitsTxt, cx + cw4/2, y + 12f, pTxt)
            }

            y += rowHeight
        }
        // Bottom border
        canvas.drawLine(left, y, right, y, ReportStyle.borderPaint)
    }

    private fun drawFooter(canvas: Canvas) {
        val y = ReportStyle.PAGE_HEIGHT - ReportStyle.MARGIN

        // Signature Lines
        val ySig = y - 40f
        canvas.drawLine(ReportStyle.MARGIN, ySig, ReportStyle.MARGIN + 150f, ySig, ReportStyle.borderPaint)
        canvas.drawText("Tested By", ReportStyle.MARGIN + 75f, ySig + 15f, Paint(ReportStyle.bodyPaint).apply { textAlign = Paint.Align.CENTER })

        canvas.drawLine(PAGE_WIDTH - ReportStyle.MARGIN - 150f, ySig, PAGE_WIDTH - ReportStyle.MARGIN, ySig, ReportStyle.borderPaint)
        canvas.drawText("Checked By", PAGE_WIDTH - ReportStyle.MARGIN - 75f, ySig + 15f, Paint(ReportStyle.bodyPaint).apply { textAlign = Paint.Align.CENTER })

        // App Branding
        canvas.drawText("Generated by Soil Master App - Professional Edition", (PAGE_WIDTH / 2).toFloat(), y, Paint(ReportStyle.labelPaint).apply { textAlign = Paint.Align.CENTER })
    }
}