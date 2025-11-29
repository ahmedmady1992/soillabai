package com.example.soillab.reports.engine.renderers

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import com.example.soillab.aggquality.SandEquivalentTestWithDetails
import java.util.Locale

class SandEquivalentReportRenderer {

    private val paintLabel = Paint().apply {
        textSize = 10f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        isAntiAlias = true
    }

    private val paintValue = Paint().apply {
        textSize = 10f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        textAlign = Paint.Align.RIGHT
        isAntiAlias = true
    }

    private val paintSectionHeader = Paint().apply {
        textSize = 12f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        color = ReportColors.HEADING_COLOR
        isAntiAlias = true
    }

    private val paintLine = Paint().apply {
        color = ReportColors.LINE_COLOR
        strokeWidth = 1f
        isAntiAlias = true
    }

    private val paintTableHead = Paint().apply {
        textSize = 10f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
        isAntiAlias = true
    }

    private val paintPrimaryResult = Paint().apply {
        textSize = 16f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        isAntiAlias = true
    }

    private val marginLeft = 40f

    fun render(canvas: Canvas, yPos: Float, contentWidth: Float, report: SandEquivalentTestWithDetails) {
        var currentY = yPos

        // Section: TEST DATA
        canvas.drawText("SAND EQUIVALENT READINGS", marginLeft, currentY, paintSectionHeader)
        currentY += 8f
        canvas.drawLine(marginLeft, currentY, marginLeft + contentWidth, currentY, paintLine)
        currentY += 25f

        // Table Header
        val colWidth = contentWidth / 4
        val col1X = marginLeft + colWidth / 2
        val col2X = marginLeft + colWidth + colWidth / 2
        val col3X = marginLeft + 2 * colWidth + colWidth / 2
        val col4X = marginLeft + 3 * colWidth + colWidth / 2

        canvas.drawText("Reading No.", col1X, currentY, paintTableHead)
        canvas.drawText("Clay (mm)", col2X, currentY, paintTableHead)
        canvas.drawText("Sand (mm)", col3X, currentY, paintTableHead)
        canvas.drawText("SE Value (%)", col4X, currentY, paintTableHead)
        
        currentY += 10f
        canvas.drawLine(marginLeft, currentY, marginLeft + contentWidth, currentY, paintLine)
        currentY += 20f

        report.readings.forEach { reading ->
            canvas.drawText(reading.readingNumber.toString(), col1X, currentY, paintLabel.apply { textAlign = Paint.Align.CENTER })
            canvas.drawText(reading.clayReading, col2X, currentY, paintLabel)
            canvas.drawText(reading.sandReading, col3X, currentY, paintLabel)
            
            val sand = reading.sandReading.toDoubleOrNull() ?: 0.0
            val clay = reading.clayReading.toDoubleOrNull() ?: 0.0
            val se = if (clay > 0) (sand / clay * 100) else 0.0
            canvas.drawText(String.format(Locale.US, "%.0f", se), col4X, currentY, paintLabel)
            
            currentY += 20f
        }

        // Section: RESULTS
        currentY += 30f
        canvas.drawText("CALCULATED RESULTS", marginLeft, currentY, paintSectionHeader)
        currentY += 8f
        canvas.drawLine(marginLeft, currentY, marginLeft + contentWidth, currentY, paintLine)
        currentY += 30f

        report.test.result?.let { result ->
            val resultValueX = marginLeft + contentWidth - 20f
            
            val avgSE = result.averageResult
            val specLimit = report.test.specLimit.toDoubleOrNull() ?: 0.0
            val isPass = avgSE >= specLimit

            canvas.drawText("Average Sand Equivalent (SE)", marginLeft + 10f, currentY, paintLabel.apply { textAlign = Paint.Align.LEFT; textSize = 12f })
            
            paintPrimaryResult.color = if (isPass) ReportColors.PASS_COLOR else ReportColors.FAIL_COLOR
            paintPrimaryResult.textAlign = Paint.Align.RIGHT
            canvas.drawText(String.format(Locale.US, "%.1f %%", avgSE), resultValueX, currentY, paintPrimaryResult)
            
            currentY += 25f
            canvas.drawText("Reported Value (Rounded Up)", marginLeft + 10f, currentY, paintLabel.apply { textSize = 10f })
            canvas.drawText("${kotlin.math.ceil(avgSE).toInt()} %", resultValueX, currentY, paintValue.apply { textSize = 10f })

            currentY += 20f
            canvas.drawText("Specification Limit", marginLeft + 10f, currentY, paintLabel)
            canvas.drawText("Min $specLimit %", resultValueX, currentY, paintValue)

            currentY += 40f
            val status = if (isPass) "PASS" else "FAIL"
            paintPrimaryResult.textAlign = Paint.Align.CENTER
            canvas.drawText("Result Status: $status", marginLeft + contentWidth / 2, currentY, paintPrimaryResult)
        }
    }
}
