package com.example.soillab.reports.engine.renderers

import android.content.Context
import android.graphics.*
import androidx.core.graphics.toColorInt
import com.example.soillab.R
import com.example.soillab.permeability.PermeabilityReport
import com.example.soillab.permeability.PermeabilityTestType
import java.util.*

class PermeabilityReportRenderer(private val context: Context) {
    private val summaryBoxHeight = 100f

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
    private val paintBoxBg = Paint().apply {
        color = "#F0F4F8".toColorInt(); style = Paint.Style.FILL
    }

    fun render(canvas: Canvas, yPos: Float, width: Float, report: PermeabilityReport) {
        var currentY = yPos

        // 1. Results Summary Box
        drawSummaryBox(canvas, currentY, width, report)
        currentY += summaryBoxHeight + 35f

        // 2. Data Table
        drawDataTable(canvas, currentY, width, report)
    }

    private fun drawSummaryBox(canvas: Canvas, y: Float, width: Float, report: PermeabilityReport) {
        val result = report.result ?: return
        val margin = 40f
        val rect = RectF(margin, y, margin + width, y + summaryBoxHeight)
        canvas.drawRect(rect, paintBoxBg)
        canvas.drawRect(rect, paintLine)

        var currentY = y + 25f
        val leftMargin = margin + 15f

        paintTextTitle.textAlign = Paint.Align.LEFT
        canvas.drawText(context.getString(R.string.rep_perm_results), leftMargin, currentY, paintTextTitle)
        currentY += 35f

        val kText = "k = ${String.format(Locale.US, "%.2E", result.permeability)} cm/s"
        paintTextBold.textSize = 14f
        paintTextBold.color = "#1565C0".toColorInt()
        canvas.drawText("${context.getString(R.string.perm_coefficient_k)}:", leftMargin, currentY, paintTextBold)
        canvas.drawText(kText, leftMargin + 180f, currentY, paintTextBold)
        
        paintTextBold.textSize = 10f; paintTextBold.color = Color.BLACK // Reset
    }

    private fun drawDataTable(canvas: Canvas, y: Float, width: Float, report: PermeabilityReport) {
        var currentY = y
        val margin = 40f
        val col1X = margin + 10f
        val col2X = margin + width * 0.5f

        paintTextBold.textAlign = Paint.Align.LEFT
        canvas.drawText(context.getString(R.string.rep_perm_test_data), margin, currentY - 10f, paintTextBold)

        val typeLabel = if (report.testType == PermeabilityTestType.CONSTANT_HEAD) 
            context.getString(R.string.perm_constant_head) else context.getString(R.string.perm_falling_head)
        canvas.drawText("Method: $typeLabel", margin + width, currentY - 10f, paintTextNormal.apply { textAlign = Paint.Align.RIGHT })
        paintTextNormal.textAlign = Paint.Align.LEFT // Reset

        val data = report.data
        if (report.testType == PermeabilityTestType.CONSTANT_HEAD) {
            drawLabelValue(canvas, context.getString(R.string.perm_sample_length_l), data.constHeadSampleLength, col1X, currentY)
            drawLabelValue(canvas, context.getString(R.string.perm_sample_area_a), data.constHeadSampleArea, col2X, currentY)
            currentY += 30f
            drawLabelValue(canvas, context.getString(R.string.perm_head_diff_h), data.constHeadHeadDiff, col1X, currentY)
            drawLabelValue(canvas, context.getString(R.string.perm_time_t), data.constHeadTime, col2X, currentY)
            currentY += 30f
            drawLabelValue(canvas, context.getString(R.string.perm_quantity_q), data.constHeadQuantity, col1X, currentY)
        } else {
            drawLabelValue(canvas, context.getString(R.string.perm_sample_length_l), data.fallHeadSampleLength, col1X, currentY)
            drawLabelValue(canvas, context.getString(R.string.perm_sample_area_a), data.fallHeadSampleArea, col2X, currentY)
            currentY += 30f
            drawLabelValue(canvas, context.getString(R.string.perm_standpipe_area_a), data.fallHeadStandpipeArea, col1X, currentY)
            drawLabelValue(canvas, context.getString(R.string.perm_time_t), data.fallHeadTime, col2X, currentY)
            currentY += 30f
            drawLabelValue(canvas, context.getString(R.string.perm_initial_head_h1), data.fallHeadInitialHead, col1X, currentY)
            drawLabelValue(canvas, context.getString(R.string.perm_final_head_h2), data.fallHeadFinalHead, col2X, currentY)
        }
    }

    private fun drawLabelValue(c: Canvas, label: String, value: String, x: Float, y: Float) {
        c.drawText(label, x, y + 10f, paintTextNormal)
        c.drawText(value, x + 180f, y + 10f, paintTextBold)
    }
}
