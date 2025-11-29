package com.example.soillab.reports.engine.renderers

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import com.example.soillab.aggquality.ParticleShapeTest
import java.util.Locale

class ParticleShapeReportRenderer {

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

    private val paintPrimaryResult = Paint().apply {
        textSize = 16f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        isAntiAlias = true
    }

    private val marginLeft = 40f

    fun render(canvas: Canvas, yPos: Float, contentWidth: Float, report: ParticleShapeTest) {
        var currentY = yPos

        // Section: TEST DATA
        canvas.drawText("PARTICLE SHAPE DATA", marginLeft, currentY, paintSectionHeader)
        currentY += 8f
        canvas.drawLine(marginLeft, currentY, marginLeft + contentWidth, currentY, paintLine)
        currentY += 25f

        val col1X = marginLeft + 10f
        val col2X = marginLeft + contentWidth - 10f
        val rowHeight = 25f

        drawRow(canvas, currentY, "Particle Type", report.data.particleType.name.replace("_", " "), col1X, col2X)
        currentY += rowHeight
        drawRow(canvas, currentY, "Caliper Ratio", report.data.ratio, col1X, col2X)
        currentY += rowHeight
        drawRow(canvas, currentY, "Total Weight of Sample (g)", report.data.initialWeight, col1X, col2X)
        currentY += rowHeight
        drawRow(canvas, currentY, "Weight Exceeding Ratio (g)", report.data.weightExceedingRatio, col1X, col2X)
        currentY += rowHeight

        // Section: RESULTS
        currentY += 30f
        canvas.drawText("CALCULATED RESULTS", marginLeft, currentY, paintSectionHeader)
        currentY += 8f
        canvas.drawLine(marginLeft, currentY, marginLeft + contentWidth, currentY, paintLine)
        currentY += 30f

        report.result?.let { result ->
            val specLimit = report.data.specLimit.toDoubleOrNull() ?: 0.0
            val isPass = result.percentExceedingRatio <= specLimit

            canvas.drawText("Percentage Exceeding Ratio", col1X, currentY, paintLabel.apply { textSize = 12f })
            
            paintPrimaryResult.color = if (isPass) ReportColors.PASS_COLOR else ReportColors.FAIL_COLOR
            paintPrimaryResult.textAlign = Paint.Align.RIGHT
            canvas.drawText(String.format(Locale.US, "%.1f %%", result.percentExceedingRatio), col2X, currentY, paintPrimaryResult)
            
            currentY += 30f
            canvas.drawText("Specification Limit", col1X, currentY, paintLabel.apply { textSize = 10f })
            canvas.drawText("Max $specLimit %", col2X, currentY, paintValue)

            currentY += 40f
            val status = if (isPass) "PASS" else "FAIL"
            paintPrimaryResult.textAlign = Paint.Align.CENTER
            canvas.drawText("Result Status: $status", marginLeft + contentWidth / 2, currentY, paintPrimaryResult)
        }
    }

    private fun drawRow(canvas: Canvas, y: Float, label: String, value: String, labelX: Float, valueX: Float) {
        canvas.drawText(label, labelX, y, paintLabel)
        canvas.drawText(value, valueX, y, paintValue)
    }
}
