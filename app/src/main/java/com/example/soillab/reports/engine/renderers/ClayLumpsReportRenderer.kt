package com.example.soillab.reports.engine.renderers

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import com.example.soillab.aggquality.ClayLumpsReport
import java.util.Locale

class ClayLumpsReportRenderer {

    // --- Configuration ---
    private val TABLE_HEADER_HEIGHT = 28f
    private val TABLE_ROW_HEIGHT = 22f
    private val RESULT_BOX_HEIGHT = 120f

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
    
    private val paintResultPass = Paint(paintTextBold).apply { color = Color.parseColor("#2E7D32") } // Green
    private val paintResultFail = Paint(paintTextBold).apply { color = Color.parseColor("#C62828") } // Red

    fun render(canvas: Canvas, top: Float, contentWidth: Float, report: ClayLumpsReport) {
        var currentY = top

        // 1. Data Table
        currentY = drawDataTable(canvas, currentY, contentWidth, report) + 25f

        // 2. Results Summary Box
        drawResultsBox(canvas, currentY, contentWidth, report)
    }

    private fun drawDataTable(canvas: Canvas, top: Float, width: Float, report: ClayLumpsReport): Float {
        var y = top
        val margin = 40f
        
        paintTextTitle.textAlign = Paint.Align.LEFT
        canvas.drawText("TEST MEASUREMENTS (ASTM C142)", margin, y, paintTextTitle)
        y += 20f

        val headerHeight = TABLE_HEADER_HEIGHT
        val rowHeight = TABLE_ROW_HEIGHT
        val colWidths = floatArrayOf(0.7f, 0.3f)
        val colX = floatArrayOf(margin, margin + width * 0.7f, margin + width)

        // Header
        val headerRect = RectF(margin, y, margin + width, y + headerHeight)
        canvas.drawRect(headerRect, Paint().apply { color = Color.parseColor("#E0E0E0"); style = Paint.Style.FILL })
        canvas.drawRect(headerRect, paintLine)
        
        paintTextBold.textAlign = Paint.Align.CENTER
        canvas.drawText("Parameter", colX[0] + (colX[1] - colX[0])/2, y + 18f, paintTextBold)
        canvas.drawText("Value", colX[1] + (colX[2] - colX[1])/2, y + 18f, paintTextBold)
        canvas.drawLine(colX[1], y, colX[1], y + headerHeight, paintLine)
        y += headerHeight

        // Data
        val data = listOf(
            "Initial Weight of Sample (M) (g)" to report.data.initialWeight,
            "Weight After Soaking & Sieving (R) (g)" to report.data.finalWeight
        )

        data.forEachIndexed { i, (label, value) ->
            val rowRect = RectF(margin, y, margin + width, y + rowHeight)
            if (i % 2 == 1) canvas.drawRect(rowRect, paintTableFillOdd)
            canvas.drawRect(rowRect, paintLine)

            paintTextNormal.textAlign = Paint.Align.LEFT
            canvas.drawText(label, colX[0] + 15f, y + 14f, paintTextNormal)
            paintTextNormal.textAlign = Paint.Align.CENTER
            canvas.drawText(value.ifEmpty { "-" }, colX[1] + (colX[2] - colX[1])/2, y + 14f, paintTextNormal)
            canvas.drawLine(colX[1], y, colX[1], y + rowHeight, paintLine)
            
            y += rowHeight
        }
        return y
    }

    private fun drawResultsBox(canvas: Canvas, top: Float, width: Float, report: ClayLumpsReport) {
        val result = report.result ?: return
        val margin = 40f
        val rect = RectF(margin, top, margin + width, top + RESULT_BOX_HEIGHT)
        
        canvas.drawRect(rect, paintBoxBg)
        canvas.drawRect(rect, paintLine)

        var currentY = top + 25f
        val center = margin + width / 2
        val leftMargin = margin + 20f

        paintTextTitle.textAlign = Paint.Align.CENTER
        canvas.drawText("RESULTS", center, currentY, paintTextTitle)
        
        currentY += 35f
        paintTextBold.textAlign = Paint.Align.LEFT
        paintTextNormal.textAlign = Paint.Align.LEFT
        
        canvas.drawText("Total Weight Loss:", leftMargin, currentY, paintTextBold)
        canvas.drawText("${String.format(Locale.US, "%.2f", result.weightLoss)} g", leftMargin + 150f, currentY, paintTextNormal)
        
        currentY += 25f
        canvas.drawText("Clay Lumps & Friable Particles (%):", leftMargin, currentY, paintTextBold)
        val pctPaint = Paint(paintTextBold).apply { textSize = 14f }
        canvas.drawText("${String.format(Locale.US, "%.2f", result.percentLoss)} %", leftMargin + 250f, currentY, pctPaint)
        
        // Spec Check
        val spec = report.data.specLimit.toDoubleOrNull()
        if (spec != null) {
            currentY += 30f
            val isPass = result.percentLoss <= spec
            val status = if(isPass) "PASS" else "FAIL"
            val paint = if(isPass) paintResultPass else paintResultFail
            
            canvas.drawText("Status (Max Limit: $spec%):", leftMargin, currentY, paintTextBold)
            canvas.drawText(status, leftMargin + 180f, currentY, paint)
        }
    }
}
