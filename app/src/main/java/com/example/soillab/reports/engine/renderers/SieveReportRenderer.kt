package com.example.soillab.reports.engine.renderers

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import com.example.soillab.reports.engine.ReportStyle
import com.example.soillab.reports.engine.renderers.ReportRenderer
import kotlin.math.log10

data class SieveReportPayload(
    val projectInfo: Map<String, String>,
    val tableData: List<SieveReportData>,
    val chartPoints: List<Pair<Double, Double>>,
    val classification: String,
    val remarks: String,
    val labels: SieveReportLabels,
    val specLimits: List<SpecLimitPoint>? = null
)

data class SpecLimitPoint(val size: Double, val min: Float, val max: Float)

data class SieveReportLabels(
    val sizeHeader: String, val retHeader: String, val passHeader: String,
    val xAxis: String, val yAxis: String, val classTitle: String, val remarksTitle: String
)

data class SieveReportData(val size: String, val sizeVal: Double, val ret: String, val pass: String, val spec: String)

class SieveReportRenderer(private val payload: SieveReportPayload) : ReportRenderer {

    private val minSize = 0.001
    private val maxSize = 100.0

    private val standardSieveLabels = listOf(
        Pair("No.200", 0.075), Pair("No.100", 0.150), Pair("No.40", 0.425),
        Pair("No.10", 2.00), Pair("No.4", 4.75), Pair("3/8\"", 9.5),
        Pair("3/4\"", 19.0), Pair("1\"", 25.0), Pair("1.5\"", 37.5),
        Pair("2\"", 50.0), Pair("3\"", 75.0)
    )

    override fun draw(canvas: Canvas, contentRect: RectF, reportStyle: ReportStyle) {
        val majorGridPaint = Paint().apply { style = Paint.Style.STROKE; strokeWidth = 0.8f; color = Color.DKGRAY; alpha = 100 }
        val minorGridPaint = Paint().apply { style = Paint.Style.STROKE; strokeWidth = 0.4f; color = Color.LTGRAY; alpha = 80 }
        val axisTextPaint = Paint(reportStyle.textPaint).apply { textSize = 7f; textAlign = Paint.Align.CENTER; color = Color.DKGRAY }
        val sieveLabelPaint = Paint(reportStyle.boldTextPaint).apply { textSize = 6f; textAlign = Paint.Align.LEFT; color = Color.BLACK }
        val labelTextPaint = Paint(reportStyle.boldTextPaint).apply { textSize = 9f; textAlign = Paint.Align.CENTER }
        val curvePaint = Paint().apply { color = Color.parseColor("#1976D2"); strokeWidth = 1.8f; style = Paint.Style.STROKE; isAntiAlias = true; strokeJoin = Paint.Join.ROUND; strokeCap = Paint.Cap.ROUND }
        val specPaint = Paint().apply { color = Color.RED; strokeWidth = 1.2f; style = Paint.Style.STROKE; pathEffect = DashPathEffect(floatArrayOf(5f, 5f), 0f); isAntiAlias = true }
        val pointPaint = Paint().apply { color = Color.parseColor("#D32F2F"); style = Paint.Style.FILL; isAntiAlias = true }
        val borderPaint = Paint().apply { style = Paint.Style.STROKE; strokeWidth = 1.0f; color = Color.BLACK }

        val headerHeight = 110f
        val footerHeight = 80f
        val spacing = 15f
        val headerRect = RectF(contentRect.left, contentRect.top, contentRect.right, contentRect.top + headerHeight)

        drawProjectInfoTable(canvas, headerRect, payload.projectInfo, reportStyle)

        val bodyTop = headerRect.bottom + spacing
        val bodyBottom = contentRect.bottom - footerHeight - spacing
        val tableWidth = contentRect.width() * 0.32f
        val chartRect = RectF(contentRect.left + tableWidth + 20f, bodyTop, contentRect.right, bodyBottom - 30f)

        drawResultsTable(canvas, contentRect.left, bodyTop, tableWidth, reportStyle)

        // Background for soil types inside chart area
        drawSoilTypeBackground(canvas, chartRect)

        drawChartWithSpecs(canvas, chartRect, payload.chartPoints, payload.specLimits, majorGridPaint, minorGridPaint, borderPaint, axisTextPaint, sieveLabelPaint, labelTextPaint, curvePaint, specPaint, pointPaint)

        val footerRect = RectF(contentRect.left, contentRect.bottom - footerHeight, contentRect.right, contentRect.bottom)
        drawClassificationBox(canvas, footerRect, reportStyle)
    }

    private fun drawSoilTypeBackground(canvas: Canvas, rect: RectF) {
        // Draw regions for Gravel, Sand, Fines
        val logMin = log10(minSize)
        val logMax = log10(maxSize)
        val chartWidth = rect.width()

        fun getX(size: Double): Float {
            return rect.left + ((log10(size) - logMin) / (logMax - logMin) * chartWidth).toFloat()
        }

        val x4_75 = getX(4.75).coerceIn(rect.left, rect.right)
        val x0_075 = getX(0.075).coerceIn(rect.left, rect.right)

        val labelPaint = Paint().apply { color = Color.LTGRAY; textSize = 20f; textAlign = Paint.Align.CENTER; alpha = 40 }

        // Gravel Region (> 4.75)
        if (x4_75 < rect.right) {
            canvas.drawText("GRAVEL", (x4_75 + rect.right) / 2, rect.top + 40f, labelPaint)
            canvas.drawLine(x4_75, rect.top, x4_75, rect.bottom, Paint().apply { color = Color.LTGRAY; strokeWidth = 2f })
        }
        // Sand Region (0.075 - 4.75)
        if (x0_075 < x4_75) {
            canvas.drawText("SAND", (x0_075 + x4_75) / 2, rect.top + 40f, labelPaint)
            canvas.drawLine(x0_075, rect.top, x0_075, rect.bottom, Paint().apply { color = Color.LTGRAY; strokeWidth = 2f })
        }
        // Fines Region (< 0.075)
        if (rect.left < x0_075) {
            canvas.drawText("FINES", (rect.left + x0_075) / 2, rect.top + 40f, labelPaint)
        }
    }

    private fun drawChartWithSpecs(
        canvas: Canvas, rect: RectF, points: List<Pair<Double, Double>>, specLimits: List<SpecLimitPoint>?,
        majorGrid: Paint, minorGrid: Paint, borderPaint: Paint, textPaint: Paint, sieveLabelPaint: Paint, labelPaint: Paint,
        curvePaint: Paint, specPaint: Paint, pointPaint: Paint
    ) {
        canvas.drawRect(rect, borderPaint)
        val logMin = log10(minSize)
        val logMax = log10(maxSize)
        val chartWidth = rect.width()
        val chartHeight = rect.height()

        val cycles = listOf(0.001, 0.01, 0.1, 1.0, 10.0)
        cycles.forEach { base ->
            for (i in 1..9) {
                val value = base * i
                if (value > maxSize) break
                val xPos = rect.left + ((log10(value) - logMin) / (logMax - logMin) * chartWidth).toFloat()
                val isMajor = (i == 1)
                canvas.drawLine(xPos, rect.top, xPos, rect.bottom, if (isMajor) majorGrid else minorGrid)
                if (isMajor) {
                    canvas.drawText(formatLogLabel(value), xPos, rect.top - 4f, textPaint)
                    canvas.drawLine(xPos, rect.top, xPos, rect.top - 3f, borderPaint)
                }
            }
        }
        canvas.drawText("100", rect.right, rect.top - 4f, textPaint)

        standardSieveLabels.forEach { (name, size) ->
            if (size in minSize..maxSize) {
                val xPos = rect.left + ((log10(size) - logMin) / (logMax - logMin) * chartWidth).toFloat()
                canvas.drawLine(xPos, rect.bottom, xPos, rect.bottom + 4f, borderPaint)
                canvas.save()
                canvas.rotate(-45f, xPos, rect.bottom + 8f)
                canvas.drawText(name, xPos, rect.bottom + 8f, sieveLabelPaint)
                canvas.restore()
            }
        }

        for (i in 0..100 step 10) {
            val yPos = rect.bottom - (i / 100f * chartHeight)
            canvas.drawLine(rect.left, yPos, rect.right, yPos, if (i % 50 == 0) majorGrid else minorGrid)
            if (i % 20 == 0) {
                canvas.drawText(i.toString(), rect.left - 4f, yPos + 3f, Paint(textPaint).apply { textAlign = Paint.Align.RIGHT })
            }
        }

        canvas.drawText(payload.labels.xAxis, rect.centerX(), rect.bottom + 35f, labelPaint)
        canvas.save()
        canvas.rotate(-90f, rect.left - 20f, rect.centerY())
        canvas.drawText(payload.labels.yAxis, rect.left - 20f, rect.centerY(), labelPaint)
        canvas.restore()

        if (specLimits != null && specLimits.isNotEmpty()) {
            val minPath = Path()
            val maxPath = Path()
            var first = true
            specLimits.sortedBy { it.size }.forEach { p ->
                if (p.size in minSize..maxSize) {
                    val x = rect.left + ((log10(p.size) - logMin) / (logMax - logMin) * chartWidth).toFloat()
                    val yMin = rect.bottom - (p.min / 100f * chartHeight)
                    val yMax = rect.bottom - (p.max / 100f * chartHeight)
                    if (first) { minPath.moveTo(x, yMin); maxPath.moveTo(x, yMax); first = false } else { minPath.lineTo(x, yMin); maxPath.lineTo(x, yMax) }
                }
            }
            canvas.drawPath(minPath, specPaint)
            canvas.drawPath(maxPath, specPaint)
        }

        if (points.isNotEmpty()) {
            val path = Path()
            var hasPoint = false
            points.filter { it.first in minSize..maxSize }.sortedBy { it.first }.forEach { point ->
                val x = rect.left + ((log10(point.first) - logMin) / (logMax - logMin) * chartWidth).toFloat()
                val y = rect.bottom - (point.second.toFloat() / 100f * chartHeight)
                if (!hasPoint) { path.moveTo(x, y); hasPoint = true } else { path.lineTo(x, y) }
                canvas.drawCircle(x, y, 2.5f, pointPaint)
            }
            canvas.drawPath(path, curvePaint)
        }
    }

    private fun formatLogLabel(value: Double): String = when { value >= 100 -> "100"; value >= 10 -> "10"; value >= 1 -> "1"; value >= 0.1 -> "0.1"; else -> "0.01" }

    private fun drawProjectInfoTable(c: Canvas, r: RectF, info: Map<String, String>, reportStyle: ReportStyle) {
        c.drawRect(r, reportStyle.borderPaint)
        val rows = 4
        val rowHeight = r.height() / rows
        val col1Width = r.width() * 0.15f
        val col2Width = r.width() * 0.35f
        val col3Width = r.width() * 0.15f
        var currentY = r.top
        val pLabel = Paint(reportStyle.boldTextPaint).apply { textAlign = Paint.Align.LEFT; textSize = 8f }
        val pValue = Paint(reportStyle.textPaint).apply { textAlign = Paint.Align.LEFT; textSize = 8f }
        val keys = info.keys.toList()
        for (i in 0 until rows) {
            val yText = currentY + rowHeight/2 + 3f
            if (i < keys.size) { val k = keys[i]; c.drawText("$k:", r.left + 5f, yText, pLabel); c.drawText(info[k] ?: "", r.left + col1Width, yText, pValue) }
            val rightIndex = i + rows
            if (rightIndex < keys.size) { val k = keys[rightIndex]; c.drawText("$k:", r.left + col1Width + col2Width + 5f, yText, pLabel); c.drawText(info[k] ?: "", r.left + col1Width + col2Width + col3Width, yText, pValue) }
            if (i < rows - 1) { c.drawLine(r.left, currentY + rowHeight, r.right, currentY + rowHeight, reportStyle.thinBorderPaint) }
            currentY += rowHeight
        }
    }

    private fun drawResultsTable(canvas: Canvas, startX: Float, startY: Float, width: Float, reportStyle: ReportStyle) {
        val headers = listOf(payload.labels.sizeHeader, payload.labels.retHeader, payload.labels.passHeader)
        val colW = width / 3
        var y = startY
        var x = startX
        headers.forEach { h -> drawCell(canvas, h, x, y, colW, 20f, true, reportStyle); x += colW }
        y += 20f
        payload.tableData.forEach { row ->
            x = startX
            listOf(row.size, row.ret.replace("-", ""), row.pass).forEach { cell -> drawCell(canvas, cell, x, y, colW, 16f, false, reportStyle); x += colW }
            y += 16f
        }
        canvas.drawLine(startX, y, startX + width, y, reportStyle.borderPaint)
    }

    private fun drawClassificationBox(c: Canvas, r: RectF, reportStyle: ReportStyle) {
        c.drawRect(r, reportStyle.borderPaint)
        val midX = r.centerX()
        c.drawLine(midX, r.top, midX, r.bottom, reportStyle.borderPaint)
        val headerP = Paint(reportStyle.boldTextPaint).apply { textAlign = Paint.Align.LEFT; textSize = 9f; color = Color.DKGRAY }
        val textP = Paint(reportStyle.textPaint).apply { textAlign = Paint.Align.LEFT; textSize = 9f }
        c.drawText(payload.labels.classTitle, r.left + 10f, r.top + 15f, headerP)
        var yC = r.top + 35f
        payload.classification.split("\n").forEach { line -> c.drawText(line, r.left + 10f, yC, textP); yC += 15f }
        c.drawText(payload.labels.remarksTitle, midX + 10f, r.top + 15f, headerP)
        c.drawText(payload.remarks, midX + 10f, r.top + 35f, textP)
    }

    private fun drawCell(c: Canvas, text: String, x: Float, y: Float, w: Float, h: Float, isHeader: Boolean, reportStyle: ReportStyle) {
        val r = RectF(x, y, x + w, y + h)
        if (isHeader) c.drawRect(r, Paint().apply { color = Color.parseColor("#EEEEEE"); style = Paint.Style.FILL })
        c.drawRect(r, reportStyle.thinBorderPaint)
        val paint = if (isHeader) reportStyle.boldTextPaint else reportStyle.textPaint
        val textY = y + (h / 2) - ((paint.descent() - paint.ascent()) / 2) - paint.ascent()
        c.drawText(text, x + w / 2, textY, paint)
    }
}