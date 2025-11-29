package com.example.soillab.reports.engine.renderers

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import com.example.soillab.correction.OversizeCorrectionReport
import java.util.Locale

class OversizeCorrectionReportRenderer {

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
        textSize = 15f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        isAntiAlias = true
    }

    private val marginLeft = 40f

    fun render(canvas: Canvas, yPos: Float, contentWidth: Float, report: OversizeCorrectionReport) {
        var currentY = yPos

        // Section: TEST DATA
        canvas.drawText("TEST INPUT DATA", marginLeft, currentY, paintSectionHeader)
        currentY += 8f
        canvas.drawLine(marginLeft, currentY, marginLeft + contentWidth, currentY, paintLine)
        currentY += 20f

        val col1LabelX = marginLeft + 10f
        val col1ValueX = marginLeft + (contentWidth * 0.45f)
        val col2LabelX = marginLeft + (contentWidth * 0.55f)
        val col2ValueX = marginLeft + contentWidth - 10f
        val rowHeight = 25f

        drawRow(canvas, currentY, "Percent Fine (Pf) (%)", report.data.percentFine, col1LabelX, col1ValueX)
        drawRow(canvas, currentY, "Fine Dry Density (γd,f)", report.data.fineDryDensity, col2LabelX, col2ValueX)
        currentY += rowHeight

        drawRow(canvas, currentY, "Fine Water Content (wf) (%)", report.data.fineWaterContent, col1LabelX, col1ValueX)
        drawRow(canvas, currentY, "Coarse Spec. Gravity (Gs,c)", report.data.coarseSpecGravity, col2LabelX, col2ValueX)
        currentY += rowHeight

        drawRow(canvas, currentY, "Coarse Water Content (wc) (%)", report.data.coarseWaterContent, col1LabelX, col1ValueX)
        drawRow(canvas, currentY, "Unit Weight Water (γw)", report.data.unitWeightWater, col2LabelX, col2ValueX)
        currentY += rowHeight

        // Section: RESULTS
        currentY += 30f
        canvas.drawText("CALCULATED RESULTS (ASTM D4718)", marginLeft, currentY, paintSectionHeader)
        currentY += 8f
        canvas.drawLine(marginLeft, currentY, marginLeft + contentWidth, currentY, paintLine)
        currentY += 25f

        report.result?.let { result ->
            val resultValueX = marginLeft + contentWidth - 20f

            drawResultRow(canvas, currentY, "Percent Coarse (Pc)", String.format(Locale.US, "%.1f %%", result.percentCoarse), col1LabelX, resultValueX)
            currentY += rowHeight
            
            drawResultRow(canvas, currentY, "Corrected Water Content (wT)", String.format(Locale.US, "%.1f %%", result.correctedWaterContent), col1LabelX, resultValueX)
            currentY += rowHeight + 10f

            canvas.drawLine(marginLeft, currentY - 5f, marginLeft + contentWidth, currentY - 5f, paintLine)
            
            paintPrimaryResult.color = ReportColors.HEADING_COLOR
            canvas.drawText("Corrected Dry Density (γd,T)", col1LabelX, currentY + 10f, paintPrimaryResult)
            
            val originalAlign = paintPrimaryResult.textAlign
            paintPrimaryResult.textAlign = Paint.Align.RIGHT
            canvas.drawText(String.format(Locale.US, "%.3f", result.correctedDryDensity), resultValueX, currentY + 10f, paintPrimaryResult)
            paintPrimaryResult.textAlign = originalAlign
        }
    }

    private fun drawRow(canvas: Canvas, y: Float, label: String, value: String, labelX: Float, valueX: Float) {
        canvas.drawText(label, labelX, y, paintLabel)
        canvas.drawText(value.ifEmpty { "-" }, valueX, y, paintValue)
    }
    
    private fun drawResultRow(canvas: Canvas, y: Float, label: String, value: String, labelX: Float, valueX: Float) {
        canvas.drawText(label, labelX, y, paintLabel)
        canvas.drawText(value, valueX, y, paintValue)
    }
}
