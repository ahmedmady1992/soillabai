package com.example.soillab.reports.engine.renderers

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import com.example.soillab.dcp.DcpReadingPoint
import com.example.soillab.dcp.DcpResult
import java.util.Locale

class DcpReportRenderer {

    private val paintTableHeader = Paint().apply {
        color = Color.BLACK
        textSize = 9f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
        isAntiAlias = true
    }

    private val paintTableCell = Paint().apply {
        color = Color.BLACK
        textSize = 9f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        textAlign = Paint.Align.CENTER
        isAntiAlias = true
    }

    private val paintLine = Paint().apply {
        color = Color.DKGRAY
        strokeWidth = 0.5f
        style = Paint.Style.STROKE
    }

    private val paintSectionTitle = Paint().apply {
        color = Color.BLACK
        textSize = 12f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        textAlign = Paint.Align.LEFT
        isAntiAlias = true
    }
    
    private val paintResultHeader = Paint(paintTableHeader).apply{
        textAlign = Paint.Align.LEFT
    }
     private val paintResultCell = Paint(paintTableCell).apply{
        textAlign = Paint.Align.LEFT
    }


    fun render(canvas: Canvas, startY: Float, width: Float, readings: List<DcpReadingPoint>, result: DcpResult) {
        var currentY = startY
        val tableStartX = 40f
        val readingsTableWidth = width * 0.5f // Use 50% of width for readings table
        val resultsTableWidth = width * 0.45f // Use 45% for results table
        val tablesGap = width * 0.05f

        // --- Section Title ---
        canvas.drawText("DCP Test Results (ASTM D6951)", tableStartX, currentY, paintSectionTitle)
        currentY += 25

        // --- Readings Table ---
        drawReadingsTable(canvas, currentY, readingsTableWidth, readings)

        // --- Results Table ---
        drawResultsTable(canvas, currentY, tableStartX + readingsTableWidth + tablesGap, resultsTableWidth, result)
    }

    private fun drawReadingsTable(canvas: Canvas, startY: Float, width: Float, readings: List<DcpReadingPoint>) {
        var currentY = startY
        val tableStartX = 40f
        val rowHeight = 18f
        val numColumns = 2
        val colWidth = width / numColumns
        val tableHeaderY = currentY + 13

        // Header
        canvas.drawText("Cumulative Blows", tableStartX + colWidth / 2, tableHeaderY, paintTableHeader)
        canvas.drawText("Cum. Pen. (mm)", tableStartX + colWidth + colWidth / 2, tableHeaderY, paintTableHeader)
        currentY += rowHeight
        canvas.drawLine(tableStartX, currentY, tableStartX + width, currentY, paintLine)

        // Rows
        readings.forEach { reading ->
            currentY += rowHeight
            val rowTextY = currentY - 5
            canvas.drawText(reading.cumulativeBlows, tableStartX + colWidth / 2, rowTextY, paintTableCell)
            canvas.drawText(reading.cumulativePenetration, tableStartX + colWidth + colWidth / 2, rowTextY, paintTableCell)
            canvas.drawLine(tableStartX, currentY, tableStartX + width, currentY, paintLine)
        }
    }
    
    private fun drawResultsTable(canvas: Canvas, startY: Float, startX: Float, width: Float, result: DcpResult) {
        var currentY = startY
        val rowHeight = 18f
        
        // Header
        val headerY = currentY + 13
        canvas.drawText("Layer Depth (mm)", startX + 10, headerY, paintResultHeader)
        canvas.drawText("Avg. CBR (%)", startX + width - 50, headerY, paintResultHeader)
        currentY += rowHeight
        canvas.drawLine(startX, currentY, startX + width, currentY, paintLine)
        
        // Rows
        result.layers.forEach{ layer ->
            currentY += rowHeight
            val rowTextY = currentY - 5
            val depthText = "${String.format(Locale.US, "%.0f", layer.depthStart)} - ${String.format(Locale.US, "%.0f", layer.depthEnd)}"
            canvas.drawText(depthText, startX + 10, rowTextY, paintResultCell)
            canvas.drawText(String.format(Locale.US, "%.1f", layer.estimatedCbr), startX + width - 50, rowTextY, paintResultCell)
            canvas.drawLine(startX, currentY, startX + width, currentY, paintLine)
        }
    }
}