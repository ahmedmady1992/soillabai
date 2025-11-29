package com.example.soillab.reports.engine.renderers

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import com.example.soillab.reports.engine.ReportStyle

// Data class for report rows
data class ProctorReportData(val moisture: String, val density: String)

class ProctorReportRenderer(
    private val trials: List<ProctorReportData>,
    private val chartPoints: List<Pair<Float, Float>>, // Normalized (0..1)
    private val resultMdd: String,
    private val resultOmc: String
) : ReportRenderer {

    // 🟢 Changed parameter name 'style' to 'reportStyle' to avoid shadowing Paint.style
    override fun draw(canvas: Canvas, contentRect: RectF, reportStyle: ReportStyle) {
        var y = contentRect.top + 20
        val rowH = 25f
        val colW = (contentRect.width() - 20) / 6
        var x = contentRect.left + 10

        // 1. Result Summary
        drawCell(canvas, "Max Dry Density (MDD): $resultMdd", x, y - 15, contentRect.width()/2 - 10, 25f, true, reportStyle)
        drawCell(canvas, "Optimum Moisture (OMC): $resultOmc", contentRect.centerX(), y - 15, contentRect.width()/2 - 10, 25f, true, reportStyle)
        y += 35

        // 2. Table
        // Row 1: Trial Numbers
        drawCell(canvas, "Trial No", x, y, colW*2, rowH, true, reportStyle)
        x += colW*2
        for(i in 1..4) {
            drawCell(canvas, "$i", x, y, colW, rowH, true, reportStyle)
            x += colW
        }
        y += rowH

        // Row 2: Moisture
        x = contentRect.left + 10
        drawCell(canvas, "Moisture Content %", x, y, colW*2, rowH, true, reportStyle)
        x += colW*2
        trials.forEach {
            drawCell(canvas, it.moisture, x, y, colW, rowH, false, reportStyle)
            x += colW
        }
        for(i in trials.size until 4) {
            drawCell(canvas, "-", x, y, colW, rowH, false, reportStyle)
            x += colW
        }
        y += rowH

        // Row 3: Density
        x = contentRect.left + 10
        drawCell(canvas, "Dry Density", x, y, colW*2, rowH, true, reportStyle)
        x += colW*2
        trials.forEach {
            drawCell(canvas, it.density, x, y, colW, rowH, false, reportStyle)
            x += colW
        }
        for(i in trials.size until 4) {
            drawCell(canvas, "-", x, y, colW, rowH, false, reportStyle)
            x += colW
        }
        y += rowH + 20

        // 3. Chart
        val chartRect = RectF(contentRect.left + 50, y, contentRect.right - 20, contentRect.bottom - 30)

        // Draw Border
        canvas.drawRect(chartRect, reportStyle.graphBorderPaint)

        // Draw Grid
        val gridPaint = reportStyle.graphGridPaint
        val steps = 5
        for (i in 1 until steps) {
            val yPos = chartRect.bottom - (chartRect.height() / steps) * i
            canvas.drawLine(chartRect.left, yPos, chartRect.right, yPos, gridPaint)

            val xPos = chartRect.left + (chartRect.width() / steps) * i
            canvas.drawLine(xPos, chartRect.top, xPos, chartRect.bottom, gridPaint)
        }

        // Draw Titles
        val pTitle = Paint(reportStyle.headerPaint).apply { textAlign = Paint.Align.CENTER }
        canvas.drawText("Moisture Content (%)", chartRect.centerX(), chartRect.bottom + 25, pTitle)

        canvas.save()
        canvas.rotate(-90f, chartRect.left - 25, chartRect.centerY())
        canvas.drawText("Dry Density (g/cm3)", chartRect.left - 25, chartRect.centerY(), pTitle)
        canvas.restore()

        // Draw Curve
        if (chartPoints.isNotEmpty()) {
            val path = Path()
            val startX = chartRect.left + chartPoints[0].first * chartRect.width()
            val startY = chartRect.bottom - chartPoints[0].second * chartRect.height()
            path.moveTo(startX, startY)

            val pointPaint = Paint().apply {
                color = Color.RED
                style = Paint.Style.FILL // No conflict now
            }

            for(i in 1 until chartPoints.size) {
                val pointX = chartRect.left + chartPoints[i].first * chartRect.width()
                val pointY = chartRect.bottom - chartPoints[i].second * chartRect.height()
                path.lineTo(pointX, pointY)
                canvas.drawCircle(pointX, pointY, 4f, pointPaint)
            }
            canvas.drawPath(path, reportStyle.curvePaint)
        }
    }

    private fun drawCell(c: Canvas, text: String, x: Float, y: Float, w: Float, h: Float, isHeader: Boolean, reportStyle: ReportStyle) {
        val r = RectF(x, y, x + w, y + h)
        if (isHeader) c.drawRect(r, reportStyle.tableHeaderBgPaint)
        c.drawRect(r, reportStyle.borderPaint)

        val pText = if (isHeader) Paint(reportStyle.tableHeaderPaint).apply { textAlign = Paint.Align.CENTER }
        else Paint(reportStyle.bodyPaint).apply { textAlign = Paint.Align.CENTER }

        val fontHeight = pText.descent() - pText.ascent()
        val textY = r.centerY() + fontHeight / 2 - pText.descent()

        c.drawText(text, r.centerX(), textY, pText)
    }
}