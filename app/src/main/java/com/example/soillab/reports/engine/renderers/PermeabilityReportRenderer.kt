package com.example.soillab.reports.engine.renderers

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import com.example.soillab.permeability.PermeabilityData
import com.example.soillab.permeability.PermeabilityTestType
import java.util.Locale

class PermeabilityReportRenderer {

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

    fun render(canvas: Canvas, startY: Float, width: Float, testType: PermeabilityTestType, data: PermeabilityData, result: Double) {
        var currentY = startY

        // 1. Parameters Table
        currentY = drawParametersTable(canvas, currentY, width, testType, data) + 30f

        // 2. Results Box
        drawResultsBox(canvas, currentY, width, result)
    }

    private fun drawParametersTable(canvas: Canvas, top: Float, width: Float, testType: PermeabilityTestType, data: PermeabilityData): Float {
        var y = top
        val margin = 40f
        
        val title = if (testType == PermeabilityTestType.CONSTANT_HEAD) 
            "TEST PARAMETERS (CONSTANT HEAD - ASTM D2434)" 
        else 
            "TEST PARAMETERS (FALLING HEAD - ASTM D5084)"
            
        paintTextTitle.textAlign = Paint.Align.LEFT
        canvas.drawText(title, margin, y, paintTextTitle)
        y += 20f

        val headerHeight = TABLE_HEADER_HEIGHT
        val rowHeight = TABLE_ROW_HEIGHT
        val colWidths = floatArrayOf(0.6f, 0.4f)
        val colX = floatArrayOf(margin, margin + width * 0.6f, margin + width)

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
        if (testType == PermeabilityTestType.CONSTANT_HEAD) {
            params.add("Sample Length (L)" to "${data.constHeadSampleLength} cm")
            params.add("Sample Area (A)" to "${data.constHeadSampleArea} cm²")
            params.add("Constant Head Difference (h)" to "${data.constHeadHeadDiff} cm")
            params.add("Time Interval (t)" to "${data.constHeadTime} sec")
            params.add("Quantity of Flow (Q)" to "${data.constHeadQuantity} cm³")
        } else {
            params.add("Sample Length (L)" to "${data.fallHeadSampleLength} cm")
            params.add("Sample Area (A)" to "${data.fallHeadSampleArea} cm²")
            params.add("Standpipe Area (a)" to "${data.fallHeadStandpipeArea} cm²")
            params.add("Initial Head (h1)" to "${data.fallHeadInitialHead} cm")
            params.add("Final Head (h2)" to "${data.fallHeadFinalHead} cm")
            params.add("Time Interval (t)" to "${data.fallHeadTime} sec")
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

    private fun drawResultsBox(canvas: Canvas, top: Float, width: Float, result: Double) {
        val margin = 40f
        val rect = RectF(margin, top, margin + width, top + RESULT_BOX_HEIGHT)
        
        canvas.drawRect(rect, paintBoxBg)
        canvas.drawRect(rect, paintLine)

        var currentY = top + 35f
        val center = margin + width / 2

        paintTextTitle.textAlign = Paint.Align.CENTER
        canvas.drawText("PERMEABILITY COEFFICIENT", center, currentY, paintTextTitle)
        
        currentY += 45f
        // Result in Scientific Notation
        val formattedResult = String.format(Locale.US, "K = %.2E cm/s", result)
        canvas.drawText(formattedResult, center, currentY, paintBigResult)
        
        currentY += 25f
        // Classification hint
        val classification = when {
            result > 1.0 -> "Clean Gravel"
            result > 1e-3 -> "Clean Sand / Sand-Gravel"
            result > 1e-5 -> "Very Fine Sand"
            result > 1e-7 -> "Silt / Silty Clay"
            else -> "Clay"
        }
        paintTextNormal.textAlign = Paint.Align.CENTER
        canvas.drawText("Typical Soil Type: $classification", center, currentY, paintTextNormal)
    }
}
