package com.example.soillab.reports.engine.renderers

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import com.example.soillab.strength.MaterialStrengthData
import com.example.soillab.strength.StrengthTestType
import java.util.Locale

class MaterialStrengthReportRenderer {

    // --- Configuration ---
    private val TABLE_HEADER_HEIGHT = 28f
    private val TABLE_ROW_HEIGHT = 22f
    private val RESULT_BOX_HEIGHT = 140f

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
    
    private val paintBigResult = Paint(paintTextBold).apply {
        textSize = 16f
        color = Color.parseColor("#004D40") // Dark Teal
        textAlign = Paint.Align.CENTER
    }

    fun render(canvas: Canvas, startY: Float, width: Float, testType: StrengthTestType, data: MaterialStrengthData, result: Double, unit: String) {
        var currentY = startY

        // 1. Parameters Table
        currentY = drawParametersTable(canvas, currentY, width, testType, data) + 30f

        // 2. Results Box
        drawResultsBox(canvas, currentY, width, testType, result, unit)
    }

    private fun drawParametersTable(canvas: Canvas, top: Float, width: Float, testType: StrengthTestType, data: MaterialStrengthData): Float {
        var y = top
        val margin = 40f
        
        val title = if (testType == StrengthTestType.UCS) 
            "TEST MEASUREMENTS (UCS)" 
        else 
            "TEST MEASUREMENTS (ITS)"
            
        paintTextTitle.textAlign = Paint.Align.LEFT
        canvas.drawText(title, margin, y, paintTextTitle)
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

        // Data Prep
        val params = mutableListOf<Pair<String, String>>()
        params.add("Sample Diameter" to "${data.sampleDiameter} mm")
        params.add("Sample Height" to "${data.sampleHeight} mm")
        params.add("Peak Load" to "${data.peakLoad} kN")
        
        if (testType == StrengthTestType.UCS) {
            params.add("Deformation at Peak" to "${data.deformationAtPeak} mm")
        }

        params.forEachIndexed { i, (label, value) ->
            val rowRect = RectF(margin, y, margin + width, y + rowHeight)
            if (i % 2 == 1) canvas.drawRect(rowRect, paintTableFillOdd)
            canvas.drawRect(rowRect, paintLine)

            paintTextNormal.textAlign = Paint.Align.LEFT
            canvas.drawText(label, colX[0] + 15f, y + 14f, paintTextNormal)
            paintTextNormal.textAlign = Paint.Align.CENTER
            canvas.drawText(value, colX[1] + (colX[2] - colX[1])/2, y + 14f, paintTextNormal)
            canvas.drawLine(colX[1], y, colX[1], y + rowHeight, paintLine)
            
            y += rowHeight
        }
        return y
    }

    private fun drawResultsBox(canvas: Canvas, top: Float, width: Float, testType: StrengthTestType, result: Double, unit: String) {
        val margin = 40f
        val rect = RectF(margin, top, margin + width, top + RESULT_BOX_HEIGHT)
        
        canvas.drawRect(rect, paintBoxBg)
        canvas.drawRect(rect, paintLine)

        var currentY = top + 35f
        val center = margin + width / 2

        val resultTitle = if (testType == StrengthTestType.UCS) 
            "UNCONFINED COMPRESSIVE STRENGTH" 
        else 
            "INDIRECT TENSILE STRENGTH"

        paintTextTitle.textAlign = Paint.Align.CENTER
        canvas.drawText(resultTitle, center, currentY, paintTextTitle)
        
        currentY += 45f
        
        val formattedResult = String.format(Locale.US, "%.2f %s", result, unit)
        canvas.drawText(formattedResult, center, currentY, paintBigResult)
    }
}
