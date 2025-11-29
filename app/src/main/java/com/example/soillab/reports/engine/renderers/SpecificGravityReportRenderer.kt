package com.example.soillab.reports.engine.renderers

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.core.graphics.toColorInt
import com.example.soillab.specificgravity.SpecificGravityReport
import java.util.Locale

class SpecificGravityReportRenderer {

    // --- Configuration ---
    private val tableHeaderHeight = 28f
    private val tableRowHeight = 25f
    private val resultBoxHeight = 120f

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

    private val paintLine = Paint().apply {
        color = Color.BLACK
        strokeWidth = 1f
        style = Paint.Style.STROKE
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

    fun render(canvas: Canvas, top: Float, contentWidth: Float, report: SpecificGravityReport) {
        var currentY = top

        // 1. Data Table
        currentY = drawDataTable(canvas, currentY, contentWidth, report) + 30f

        // 2. Results Summary
        drawResultsSummary(canvas, currentY, contentWidth, report)
    }

    private fun drawDataTable(canvas: Canvas, top: Float, contentWidth: Float, report: SpecificGravityReport): Float {
        var y = top
        val margin = 40f
        
        // Table Title
        paintTextTitle.textAlign = Paint.Align.LEFT
        canvas.drawText("MEASUREMENTS (ASTM D854)", margin, y, paintTextTitle)
        y += 20f

        // Column Config
        val colWidths = floatArrayOf(0.7f, 0.3f)
        val colX = FloatArray(colWidths.size + 1)
        colX[0] = margin
        colX[1] = margin + (contentWidth * colWidths[0])
        colX[2] = margin + contentWidth

        // Header
        val headerRect = RectF(margin, y, margin + contentWidth, y + tableHeaderHeight)
        val paintHeaderBg = Paint().apply { color = "#E0E0E0".toColorInt(); style = Paint.Style.FILL }
        canvas.drawRect(headerRect, paintHeaderBg)
        canvas.drawRect(headerRect, paintLine)

        paintTextBold.textAlign = Paint.Align.CENTER
        canvas.drawText("Parameter", colX[0] + (colX[1] - colX[0]) / 2, y + 18f, paintTextBold)
        canvas.drawText("Value", colX[1] + (colX[2] - colX[1]) / 2, y + 18f, paintTextBold)
        canvas.drawLine(colX[1], y, colX[1], y + tableHeaderHeight, paintLine)
        y += tableHeaderHeight

        // Data Rows
        val data = mutableListOf<Pair<String, String>>()
        if (report.fineData != null) {
            val fd = report.fineData!!
            data.add("Mass of Pycnometer (M1)" to fd.massPycnometer)
            data.add("Mass of Pycnometer + Soil (M2)" to fd.massPycnometerSoil)
            data.add("Mass of Pycnometer + Soil + Water (M3)" to fd.massPycnometerSoilWater)
            data.add("Mass of Dry Soil (Mo)" to (report.result?.massOfSoil?.toString() ?: "-"))
            data.add("Test Temperature (°C)" to fd.temperature.toString())
        }

        paintTextNormal.textAlign = Paint.Align.CENTER
        data.forEachIndexed { index, item ->
            val rowRect = RectF(margin, y, margin + contentWidth, y + tableRowHeight)
            if (index % 2 == 1) canvas.drawRect(rowRect, paintTableFillOdd)
            
            // Label (Left Align with padding)
            paintTextNormal.textAlign = Paint.Align.LEFT
            canvas.drawText(item.first, colX[0] + 15f, y + 15f, paintTextNormal)
            
            // Value (Center Align)
            paintTextNormal.textAlign = Paint.Align.CENTER
            canvas.drawText(item.second.ifEmpty { "-" }, colX[1] + (colX[2] - colX[1]) / 2, y + 15f, paintTextNormal)

            canvas.drawLine(colX[1], y, colX[1], y + tableRowHeight, paintLine)
            canvas.drawRect(rowRect, paintLine)
            y += tableRowHeight
        }

        return y
    }

    private fun drawResultsSummary(canvas: Canvas, top: Float, width: Float, report: SpecificGravityReport) {
        val result = report.result ?: return
        val margin = 40f
        val rect = RectF(margin, top, margin + width, top + resultBoxHeight)
        
        canvas.drawRect(rect, paintBoxBg)
        canvas.drawRect(rect, paintLine)

        var currentY = top + 25f
        val center = margin + width / 2

        paintTextTitle.textAlign = Paint.Align.CENTER
        canvas.drawText("RESULTS", center, currentY, paintTextTitle)
        
        currentY += 35f
        paintTextNormal.textAlign = Paint.Align.LEFT
        canvas.drawText("Correction Factor (K): ${String.format(Locale.US, "%.4f", result.correctionFactorK)}", margin + 20f, currentY, paintTextNormal)
        
        paintTextNormal.textAlign = Paint.Align.RIGHT
        canvas.drawText("Water Temp: ${result.testTemperature} °C", margin + width - 20f, currentY, paintTextNormal)

        currentY += 25f
        
        val paintBigResult = Paint(paintTextBold).apply { textSize = 16f; textAlign = Paint.Align.CENTER }
        canvas.drawText("Specific Gravity (Gs) at 20°C:  ${String.format(Locale.US, "%.3f", result.specificGravityAt20C)}", center, currentY + 15f, paintBigResult)
    }
}
