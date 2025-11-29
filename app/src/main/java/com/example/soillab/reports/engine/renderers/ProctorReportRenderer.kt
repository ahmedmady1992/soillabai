package com.example.soillab.reports.engine.renderers

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import com.example.soillab.proctor.ProctorReport
import java.util.Locale

class ProctorReportRenderer {

    private val paintText = Paint().apply {
        color = Color.BLACK
        textSize = 9f
        isAntiAlias = true
    }
    private val paintTextBold = Paint(paintText).apply { isFakeBoldText = true }
    private val paintLine = Paint().apply {
        color = Color.BLACK
        strokeWidth = 0.5f
        style = Paint.Style.STROKE
    }
    private val paintChartLine = Paint(paintLine).apply { strokeWidth = 1.5f }
    private val paintZavLine = Paint(paintChartLine).apply {
        color = Color.DKGRAY
        pathEffect = android.graphics.DashPathEffect(floatArrayOf(5f, 5f), 0f)
    }

    fun renderPageOne(canvas: Canvas, top: Float, contentWidth: Float, report: ProctorReport) {
        var currentY = top

        // 1. Draw Data Table
        currentY = drawDataTable(canvas, currentY, contentWidth, report) + 20f

        // 2. Draw Results
        currentY = drawResultsSummary(canvas, currentY, report) + 20f

        // 3. Draw Chart
        drawChart(canvas, currentY, contentWidth, report)
    }

    private fun drawDataTable(canvas: Canvas, top: Float, contentWidth: Float, report: ProctorReport): Float {
        val headers = listOf("Point No.", "Wet Soil + Mold (g)", "Moisture Content (%)", "Wet Density (g/cm³)", "Dry Density (g/cm³)")
        val colWidths = floatArrayOf(0.15f, 0.25f, 0.2f, 0.2f, 0.2f)
        val tableTop = top + 20f
        var currentY = tableTop
        val rowHeight = 18f
        val left = 40f

        // Draw Headers
        var currentX = left
        headers.forEachIndexed { index, header ->
            canvas.drawText(header, currentX + 5, currentY + rowHeight - 5, paintTextBold)
            currentX += contentWidth * colWidths[index]
        }
        currentY += rowHeight
        canvas.drawLine(left, currentY, left + contentWidth, currentY, paintLine)


        // Draw Data Rows
        val points = report.result?.points ?: emptyList()
        val moldWeight = report.parameters.moldWeight.toDoubleOrNull() ?: 0.0

        points.forEachIndexed { index, point ->
            val rowData = listOf(
                (index + 1).toString(),
                String.format(Locale.US, "%.1f", (point.wetDensity * (report.parameters.moldVolume.toDoubleOrNull() ?: 0.0)) + moldWeight),
                String.format(Locale.US, "%.2f", point.moistureContent),
                String.format(Locale.US, "%.3f", point.wetDensity),
                String.format(Locale.US, "%.3f", point.dryDensity)
            )
            currentX = left
            rowData.forEachIndexed { colIndex, data ->
                canvas.drawText(data, currentX + 5, currentY + rowHeight - 5, paintText)
                currentX += contentWidth * colWidths[colIndex]
            }
            currentY += rowHeight
        }

        // Draw Table Borders
        val tableBottom = currentY
        currentX = left
        canvas.drawRect(left, tableTop, left + contentWidth, tableBottom, paintLine)
        colWidths.forEach { width ->
            currentX += contentWidth * width
            canvas.drawLine(currentX, tableTop, currentX, tableBottom, paintLine)
        }

        return tableBottom
    }

     private fun drawResultsSummary(canvas: Canvas, top: Float, report: ProctorReport): Float {
        val result = report.result ?: return top
        val left = 40f
        val valueLeft = left + 200f
        var currentY = top

        canvas.drawText("Maximum Dry Density (MDD):", left, currentY, paintTextBold)
        canvas.drawText("${String.format(Locale.US, "%.3f", result.maxDryDensity)} g/cm³", valueLeft, currentY, paintText)
        currentY += 15f

        canvas.drawText("Optimum Moisture Content (OMC):", left, currentY, paintTextBold)
        canvas.drawText("${String.format(Locale.US, "%.1f", result.optimumMoistureContent)} %", valueLeft, currentY, paintText)

        return currentY
    }

    private fun drawChart(canvas: Canvas, top: Float, contentWidth: Float, report: ProctorReport) {
        val result = report.result ?: return
        val chartHeight = 250f
        val left = 40f
        val chartRect = RectF(left, top, left + contentWidth, top + chartHeight)
        canvas.drawRect(chartRect, paintLine)

        // Dummy text, replace with actual chart rendering logic
        canvas.drawText("Proctor Curve Chart Placeholder", chartRect.centerX() - 80, chartRect.centerY(), paintTextBold)

    }
}
