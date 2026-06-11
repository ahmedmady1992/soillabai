package com.example.soillab.reports.engine.renderers

import android.content.Context
import android.graphics.*
import androidx.core.graphics.toColorInt
import com.example.soillab.R
import com.example.soillab.specificgravity.GsFineSoilData
import com.example.soillab.specificgravity.GsTestType
import com.example.soillab.specificgravity.SpecificGravityReport
import java.util.*

class SpecificGravityReportRenderer(private val context: Context) {

    private val tableHeaderHeight = 28f
    private val tableRowHeight = 22f
    private val summaryBoxHeight = 140f

    // --- Paints ---
    private val paintTextTitle = Paint().apply {
        color = Color.BLACK; textSize = 12f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD); isAntiAlias = true
    }
    private val paintTextNormal = Paint().apply {
        color = Color.BLACK; textSize = 10f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL); isAntiAlias = true
    }
    private val paintTextBold = Paint().apply {
        color = Color.BLACK; textSize = 10f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD); isAntiAlias = true
    }
    private val paintLine = Paint().apply {
        color = Color.BLACK; strokeWidth = 1f; style = Paint.Style.STROKE; isAntiAlias = true
    }
    private val paintTableFillOdd = Paint().apply {
        color = "#F9F9F9".toColorInt(); style = Paint.Style.FILL
    }
    private val paintBoxBg = Paint().apply {
        color = "#F0F4F8".toColorInt(); style = Paint.Style.FILL
    }

    fun render(canvas: Canvas, yPos: Float, width: Float, report: SpecificGravityReport) {
        var currentY = yPos

        // 1. Summary Box
        drawSummaryBox(canvas, currentY, width, report)
        currentY += summaryBoxHeight + 30f

        // 2. Individual Trials Table
        if (report.testType == GsTestType.FINE_SOIL) {
            drawTrialsTable(canvas, currentY, width, report.trials)
        } else {
             // Handle coarse data display if needed, but primary focus is fine-grained
        }
    }

    private fun drawSummaryBox(canvas: Canvas, y: Float, width: Float, report: SpecificGravityReport) {
        val result = report.result
        val margin = 40f
        val rect = RectF(margin, y, margin + width, y + summaryBoxHeight)
        canvas.drawRect(rect, paintBoxBg)
        canvas.drawRect(rect, paintLine)

        var currentY = y + 25f
        val leftMargin = margin + 15f
        val col2X = margin + width * 0.5f

        paintTextTitle.textAlign = Paint.Align.LEFT
        canvas.drawText(context.getString(R.string.gs_results_summary), leftMargin, currentY, paintTextTitle)
        currentY += 30f

        paintTextBold.textAlign = Paint.Align.LEFT
        paintTextNormal.textAlign = Paint.Align.LEFT

        // Final Mean Gs at 20C
        canvas.drawText("${context.getString(R.string.gs_corrected_20c)}:", leftMargin, currentY, paintTextBold)
        canvas.drawText(String.format(Locale.US, "%.3f", result.specificGravityAt20C), leftMargin + 130f, currentY, paintTextBold.apply { color = "#1565C0".toColorInt() })
        paintTextBold.color = Color.BLACK // Reset

        // Std Dev
        canvas.drawText("${context.getString(R.string.gs_standard_deviation)}:", col2X, currentY, paintTextBold)
        canvas.drawText(String.format(Locale.US, "%.4f", result.standardDeviation), col2X + 110f, currentY, paintTextNormal)

        currentY += 25f
        // Calculation Method
        canvas.drawText(context.getString(R.string.gs_calculation_method), leftMargin, currentY, paintTextNormal.apply { textSize = 8.5f; color = Color.GRAY })
        paintTextNormal.color = Color.BLACK; paintTextNormal.textSize = 10f // Reset
    }

    private fun drawTrialsTable(canvas: Canvas, y: Float, width: Float, trials: List<GsFineSoilData>) {
        var currentY = y
        val margin = 40f

        paintTextBold.textAlign = Paint.Align.LEFT
        canvas.drawText(context.getString(R.string.gs_individual_results), margin, currentY - 8f, paintTextBold)

        val headers = listOf(
            context.getString(R.string.gs_trial_no),
            "W4 (g)",
            "W3 (g)",
            "W2 (g)",
            "T (°C)"
        )
        val cols = headers.size
        val colWidth = width / cols

        // Header
        val headerRect = RectF(margin, currentY, margin + width, currentY + tableHeaderHeight)
        canvas.drawRect(headerRect, Paint().apply { color = "#455A64".toColorInt(); style = Paint.Style.FILL })
        canvas.drawRect(headerRect, paintLine)

        paintTextBold.textAlign = Paint.Align.CENTER
        paintTextBold.color = Color.WHITE
        headers.forEachIndexed { i, h ->
            canvas.drawText(h, margin + (i * colWidth) + colWidth/2, currentY + 18f, paintTextBold)
            if (i > 0) canvas.drawLine(margin + (i * colWidth), currentY, margin + (i * colWidth), currentY + tableHeaderHeight, paintLine)
        }
        paintTextBold.color = Color.BLACK

        currentY += tableHeaderHeight

        // Data Rows
        paintTextNormal.textAlign = Paint.Align.CENTER
        trials.forEachIndexed { i, t ->
            val rowRect = RectF(margin, currentY, margin + width, currentY + tableRowHeight)
            if (i % 2 == 1) canvas.drawRect(rowRect, paintTableFillOdd)
            canvas.drawRect(rowRect, paintLine)

            val rowData = listOf((i + 1).toString(), t.massPycnometerWater, t.massPycnometerSoilWater, t.massPycnometerSoil, String.format(Locale.US, "%.1f", t.temperature))
            rowData.forEachIndexed { j, data ->
                canvas.drawText(data, margin + (j * colWidth) + colWidth/2, currentY + 15f, paintTextNormal)
                if (j > 0) canvas.drawLine(margin + (j * colWidth), currentY, margin + (j * colWidth), currentY + tableRowHeight, paintLine)
            }
            currentY += tableRowHeight
        }
    }
}
