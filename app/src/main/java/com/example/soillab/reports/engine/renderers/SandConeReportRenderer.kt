package com.example.soillab.reports.engine.renderers

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import com.example.soillab.fielddensity.SandConeReport
import java.util.Locale

class SandConeReportRenderer {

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

    private val paintTableFillOdd = Paint().apply {
        color = Color.parseColor("#F9F9F9")
        style = Paint.Style.FILL
    }

    private val paintBoxBg = Paint().apply {
        color = Color.parseColor("#F0F4F8")
        style = Paint.Style.FILL
    }
    
    private val paintResultPass = Paint(paintTextBold).apply { color = Color.parseColor("#2E7D32") } // Green
    private val paintResultFail = Paint(paintTextBold).apply { color = Color.parseColor("#C62828") } // Red

    fun render(canvas: Canvas, top: Float, contentWidth: Float, report: SandConeReport) {
        var currentY = top

        // 1. Calibration Data
        currentY = drawCalibrationTable(canvas, currentY, contentWidth, report) + 25f

        // 2. Field Data
        currentY = drawFieldTable(canvas, currentY, contentWidth, report) + 25f

        // 3. Results Box
        drawResultsBox(canvas, currentY, contentWidth, report)
    }

    private fun drawCalibrationTable(canvas: Canvas, top: Float, width: Float, report: SandConeReport): Float {
        var y = top
        paintTextTitle.textAlign = Paint.Align.LEFT
        canvas.drawText("CALIBRATION DATA", 40f, y, paintTextTitle)
        y += 20f

        val margin = 40f
        val tableWidth = width
        val colWidths = floatArrayOf(0.7f, 0.3f)
        val colX = floatArrayOf(margin, margin + tableWidth * 0.7f, margin + tableWidth)

        // Header
        val headerRect = RectF(margin, y, margin + width, y + TABLE_HEADER_HEIGHT)
        canvas.drawRect(headerRect, Paint().apply { color = Color.parseColor("#E0E0E0"); style = Paint.Style.FILL })
        canvas.drawRect(headerRect, paintLine)
        
        paintTextBold.textAlign = Paint.Align.CENTER
        canvas.drawText("Parameter", colX[0] + (colX[1] - colX[0])/2, y + 18f, paintTextBold)
        canvas.drawText("Value", colX[1] + (colX[2] - colX[1])/2, y + 18f, paintTextBold)
        canvas.drawLine(colX[1], y, colX[1], y + TABLE_HEADER_HEIGHT, paintLine)
        y += TABLE_HEADER_HEIGHT

        // Rows
        val data = listOf(
            "Bulk Density of Sand (g/cm³)" to report.calibrationData.sandDensity,
            "Weight of Sand in Cone (g)" to report.calibrationData.coneWeight
        )

        data.forEachIndexed { i, (label, value) ->
            val rowRect = RectF(margin, y, margin + width, y + TABLE_ROW_HEIGHT)
            if (i % 2 == 1) canvas.drawRect(rowRect, paintTableFillOdd)
            canvas.drawRect(rowRect, paintLine)

            paintTextNormal.textAlign = Paint.Align.LEFT
            canvas.drawText(label, colX[0] + 10f, y + 15f, paintTextNormal)
            paintTextNormal.textAlign = Paint.Align.CENTER
            canvas.drawText(value.ifEmpty { "-" }, colX[1] + (colX[2] - colX[1])/2, y + 15f, paintTextNormal)
            canvas.drawLine(colX[1], y, colX[1], y + TABLE_ROW_HEIGHT, paintLine)
            
            y += TABLE_ROW_HEIGHT
        }
        return y
    }

    private fun drawFieldTable(canvas: Canvas, top: Float, width: Float, report: SandConeReport): Float {
        var y = top
        paintTextTitle.textAlign = Paint.Align.LEFT
        canvas.drawText("FIELD TEST MEASUREMENTS", 40f, y, paintTextTitle)
        y += 20f

        val margin = 40f
        val tableWidth = width
        val colWidths = floatArrayOf(0.7f, 0.3f)
        val colX = floatArrayOf(margin, margin + tableWidth * 0.7f, margin + tableWidth)

        // Header
        val headerRect = RectF(margin, y, margin + width, y + TABLE_HEADER_HEIGHT)
        canvas.drawRect(headerRect, Paint().apply { color = Color.parseColor("#E0E0E0"); style = Paint.Style.FILL })
        canvas.drawRect(headerRect, paintLine)
        
        paintTextBold.textAlign = Paint.Align.CENTER
        canvas.drawText("Measurement", colX[0] + (colX[1] - colX[0])/2, y + 18f, paintTextBold)
        canvas.drawText("Reading", colX[1] + (colX[2] - colX[1])/2, y + 18f, paintTextBold)
        canvas.drawLine(colX[1], y, colX[1], y + TABLE_HEADER_HEIGHT, paintLine)
        y += TABLE_HEADER_HEIGHT

        // Rows
        val data = listOf(
            "Initial Weight of Sand + Cone (g)" to report.fieldTestData.initialWeight,
            "Final Weight of Sand + Cone (g)" to report.fieldTestData.finalWeight,
            "Weight of Wet Soil (g)" to report.fieldTestData.wetSoilWeight,
            "Moisture Content (%)" to report.fieldTestData.moistureContent
        )

        data.forEachIndexed { i, (label, value) ->
            val rowRect = RectF(margin, y, margin + width, y + TABLE_ROW_HEIGHT)
            if (i % 2 == 1) canvas.drawRect(rowRect, paintTableFillOdd)
            canvas.drawRect(rowRect, paintLine)

            paintTextNormal.textAlign = Paint.Align.LEFT
            canvas.drawText(label, colX[0] + 10f, y + 15f, paintTextNormal)
            paintTextNormal.textAlign = Paint.Align.CENTER
            canvas.drawText(value.ifEmpty { "-" }, colX[1] + (colX[2] - colX[1])/2, y + 15f, paintTextNormal)
            canvas.drawLine(colX[1], y, colX[1], y + TABLE_ROW_HEIGHT, paintLine)
            
            y += TABLE_ROW_HEIGHT
        }
        return y
    }

    private fun drawResultsBox(canvas: Canvas, top: Float, width: Float, report: SandConeReport) {
        val result = report.result ?: return
        val margin = 40f
        val rect = RectF(margin, top, margin + width, top + RESULT_BOX_HEIGHT)
        
        canvas.drawRect(rect, paintBoxBg)
        canvas.drawRect(rect, paintLine)

        var currentY = top + 25f
        val leftMargin = 55f
        val col1 = leftMargin
        val col2 = leftMargin + width * 0.5f

        paintTextTitle.textAlign = Paint.Align.LEFT
        canvas.drawText("CALCULATED RESULTS", leftMargin, currentY, paintTextTitle)
        currentY += 25f

        paintTextBold.textAlign = Paint.Align.LEFT
        paintTextNormal.textAlign = Paint.Align.LEFT

        // Row 1
        canvas.drawText("Wet Density:", col1, currentY, paintTextBold)
        canvas.drawText("${String.format(Locale.US, "%.3f", result.wetDensity)} g/cm³", col1 + 100f, currentY, paintTextNormal)

        canvas.drawText("Dry Density:", col2, currentY, paintTextBold)
        canvas.drawText("${String.format(Locale.US, "%.3f", result.dryDensity)} g/cm³", col2 + 100f, currentY, paintTextNormal)
        
        currentY += 25f
        
        // Proctor Info (if available)
        if (result.proctorMDD != null) {
            canvas.drawText("Proctor MDD:", col1, currentY, paintTextBold)
            canvas.drawText("${String.format(Locale.US, "%.3f", result.proctorMDD)} g/cm³", col1 + 100f, currentY, paintTextNormal)
            
            canvas.drawText("Compaction:", col2, currentY, paintTextBold)
            val compStr = String.format(Locale.US, "%.1f", result.compactionPercentage)
            canvas.drawText("$compStr %", col2 + 100f, currentY, paintTextNormal)
            
            currentY += 30f
            // Pass/Fail
            val req = report.fieldTestData.requiredCompaction.toDoubleOrNull() ?: 95.0
            val isPass = (result.compactionPercentage ?: 0.0) >= req
            val status = if (isPass) "PASS" else "FAIL"
            val paintStatus = if (isPass) paintResultPass else paintResultFail
            
            canvas.drawText("Status (Required ≥ ${req.toInt()}%):", col1, currentY, paintTextBold)
            canvas.drawText(status, col1 + 180f, currentY, paintStatus)
        }
    }
}
