package com.example.soillab.reports.engine

import android.graphics.Canvas
import android.graphics.Paint

// Helper class for drawing tables
internal class Table(
    private val startX: Float,
    private val startY: Float,
    private val width: Float,
    private val numCols: Int,
    private val rowHeight: Float
) {
    private var currentRow = 0
    private var y = startY
    private var colWidths: FloatArray = FloatArray(numCols) { width / numCols }

    fun setColumnWidths(widths: FloatArray) {
        if (widths.size == numCols) {
            val total = widths.sum()
            if (total > 0f) {
                for (i in 0 until numCols) {
                    colWidths[i] = width * (widths[i] / total)
                }
            }
        }
    }

    private fun getXForColumn(col: Int): Float {
        var x = startX
        for (i in 0 until col) {
            x += colWidths[i]
        }
        return x
    }

    fun setHeader(canvas: Canvas, paint: Paint, vararg texts: String) {
        if (texts.size != numCols) return
        texts.forEachIndexed { i, text ->
            canvas.drawText(text, getXForColumn(i) + 5f, y + rowHeight / 1.5f, paint)
        }
        y += rowHeight
        currentRow++
    }

    fun addRow(canvas: Canvas, paint: Paint, vararg texts: String) {
        if (texts.size != numCols) return
        texts.forEachIndexed { i, text ->
            canvas.drawText(text, getXForColumn(i) + 5f, y + rowHeight / 1.5f, paint)
        }
        y += rowHeight
        currentRow++
    }

    fun draw(canvas: Canvas, paint: Paint) {
        // Draw horizontal lines
        for (i in 0..currentRow) {
            canvas.drawLine(startX, startY + i * rowHeight, startX + width, startY + i * rowHeight, paint)
        }
        // Draw vertical lines
        var currentX = startX
        for (i in 0..numCols) {
            canvas.drawLine(currentX, startY, currentX, y, paint)
            if (i < numCols) {
                currentX += colWidths[i]
            }
        }
    }

    fun getCurrentY(): Float = y
}
