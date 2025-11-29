package com.example.soillab.reports.engine.renderers

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import com.example.soillab.unconfined.UnconfinedTestReport
import java.util.Locale

class UnconfinedReportRenderer {

    // --- Configuration ---
    private val SUMMARY_BOX_HEIGHT = 120f
    private val GRAPH_HEIGHT = 280f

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

    private val paintBoxBg = Paint().apply {
        color = Color.parseColor("#F0F4F8")
        style = Paint.Style.FILL
    }

    private val paintTableFillOdd = Paint().apply {
        color = Color.parseColor("#F9F9F9")
        style = Paint.Style.FILL
    }

    fun render(canvas: Canvas, top: Float, contentWidth: Float, report: UnconfinedTestReport) {
        var currentY = top

        // 1. Summary Results Box
        drawResultsBox(canvas, currentY, contentWidth, report)
        currentY += SUMMARY_BOX_HEIGHT + 25f

        // 2. Data Table
        drawDataTable(canvas, currentY, contentWidth, report)
    }

    private fun drawResultsBox(canvas: Canvas, top: Float, width: Float, report: UnconfinedTestReport) {
        val result = report.result ?: return
        val rect = RectF(40f, top, 40f + width, top + SUMMARY_BOX_HEIGHT)
        
        canvas.drawRect(rect, paintBoxBg)
        canvas.drawRect(rect, paintLine)

        var currentY = top + 25f
        val leftMargin = 55f
        val col1 = leftMargin
        val col2 = leftMargin + width * 0.55f

        paintTextTitle.textAlign = Paint.Align.LEFT
        canvas.drawText("TEST RESULTS (ASTM D2166)", leftMargin, currentY, paintTextTitle)
        currentY += 30f

        paintTextBold.textAlign = Paint.Align.LEFT
        paintTextNormal.textAlign = Paint.Align.LEFT

        // UCS
        canvas.drawText("Unconfined Compressive Strength (Qu):", col1, currentY, paintTextBold)
        val quValue = "${String.format(Locale.US, "%.2f", result.unconfinedCompressiveStrength)} kPa"
        canvas.drawText(quValue, col1 + 220f, currentY, paintTextNormal)

        // Shear Strength
        canvas.drawText("Shear Strength (Su):", col2, currentY, paintTextBold)
        val suValue = "${String.format(Locale.US, "%.2f", result.shearStrength)} kPa"
        canvas.drawText(suValue, col2 + 120f, currentY, paintTextNormal)

        currentY += 25f
        
        // Strain
        canvas.drawText("Axial Strain at Failure:", col1, currentY, paintTextBold)
        canvas.drawText("${String.format(Locale.US, "%.2f", result.axialStrain)} %", col1 + 220f, currentY, paintTextNormal)
    }

    private fun drawDataTable(canvas: Canvas, top: Float, width: Float, report: UnconfinedTestReport) {
        var y = top
        val margin = 40f
        
        paintTextTitle.textAlign = Paint.Align.LEFT
        canvas.drawText("SPECIMEN DATA", margin, y, paintTextTitle)
        y += 20f

        val headerHeight = 28f
        val rowHeight = 22f
        val colWidth = width / 2
        val colX = floatArrayOf(margin, margin + colWidth, margin + width)

        // Header
        val headerRect = RectF(margin, y, margin + width, y + headerHeight)
        canvas.drawRect(headerRect, Paint().apply { color = Color.parseColor("#E0E0E0"); style = Paint.Style.FILL })
        canvas.drawRect(headerRect, paintLine)

        paintTextBold.textAlign = Paint.Align.CENTER
        canvas.drawText("Parameter", colX[0] + colWidth/2, y + 18f, paintTextBold)
        canvas.drawText("Value", colX[1] + colWidth/2, y + 18f, paintTextBold)
        canvas.drawLine(colX[1], y, colX[1], y + headerHeight, paintLine)
        y += headerHeight

        // Rows
        val data = listOf(
            "Sample Diameter (mm)" to report.data.sampleDiameter,
            "Sample Height (mm)" to report.data.sampleHeight,
            "Sample Mass (g)" to report.data.sampleMass,
            "Max Load (N)" to report.data.maxLoad,
            "Axial Deformation (mm)" to report.data.axialDeformation
        )

        val result = report.result
        val extraData = if(result != null) listOf(
            "Initial Area (cm²)" to String.format(Locale.US, "%.2f", result.sampleArea * 10000),
            "Corrected Area (cm²)" to String.format(Locale.US, "%.2f", result.correctedArea * 10000)
        ) else emptyList()

        (data + extraData).forEachIndexed { i, (label, value) ->
            val rowRect = RectF(margin, y, margin + width, y + rowHeight)
            if (i % 2 == 1) canvas.drawRect(rowRect, paintTableFillOdd)
            canvas.drawRect(rowRect, paintLine)

            paintTextNormal.textAlign = Paint.Align.LEFT
            canvas.drawText(label, colX[0] + 15f, y + 15f, paintTextNormal)
            paintTextNormal.textAlign = Paint.Align.CENTER
            canvas.drawText(value.ifEmpty { "-" }, colX[1] + colWidth/2, y + 15f, paintTextNormal)
            canvas.drawLine(colX[1], y, colX[1], y + rowHeight, paintLine)
            y += rowHeight
        }
    }
}
