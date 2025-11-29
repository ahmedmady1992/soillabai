package com.example.soillab.reports.engine.renderers

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import com.example.soillab.triaxial.TriaxialTestReport
import java.util.Locale

class TriaxialReportRenderer {

    // --- Configuration ---
    private val TABLE_HEADER_HEIGHT = 28f
    private val TABLE_ROW_HEIGHT = 22f
    private val SUMMARY_BOX_HEIGHT = 100f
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

    private val paintTextSmall = Paint().apply {
        color = Color.DKGRAY
        textSize = 8f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        textAlign = Paint.Align.CENTER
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

    fun render(canvas: Canvas, top: Float, contentWidth: Float, report: TriaxialTestReport) {
        var currentY = top

        // 1. Summary Results Box
        drawResultsBox(canvas, currentY, contentWidth, report)
        currentY += SUMMARY_BOX_HEIGHT + 25f

        // 2. Chart Placeholder (p-q or Mohr Circles)
        drawChartPlaceholder(canvas, currentY, contentWidth)
        currentY += GRAPH_HEIGHT + 25f

        // 3. Specimens Table
        drawSpecimensTable(canvas, currentY, contentWidth, report)
    }

    private fun drawResultsBox(canvas: Canvas, top: Float, width: Float, report: TriaxialTestReport) {
        val result = report.result ?: return
        val rect = RectF(40f, top, 40f + width, top + SUMMARY_BOX_HEIGHT)
        
        canvas.drawRect(rect, paintBoxBg)
        canvas.drawRect(rect, paintLine)

        var currentY = top + 25f
        val leftMargin = 55f
        val col1 = leftMargin
        val col2 = leftMargin + width * 0.5f

        paintTextTitle.textAlign = Paint.Align.LEFT
        canvas.drawText("SHEAR STRENGTH PARAMETERS (ASTM D2850/D4767)", leftMargin, currentY, paintTextTitle)
        currentY += 30f

        paintTextBold.textAlign = Paint.Align.LEFT
        paintTextNormal.textAlign = Paint.Align.LEFT

        // Cohesion
        canvas.drawText("Cohesion (c):", col1, currentY, paintTextBold)
        canvas.drawText("${String.format(Locale.US, "%.2f", result.cohesion)} kPa", col1 + 120f, currentY, paintTextNormal)

        // Friction Angle
        canvas.drawText("Friction Angle (φ):", col2, currentY, paintTextBold)
        canvas.drawText("${String.format(Locale.US, "%.2f", result.frictionAngle)}°", col2 + 150f, currentY, paintTextNormal)
        
        currentY += 25f
        
        // Sample Dimensions
        canvas.drawText("Sample Size (D x H):", col1, currentY, paintTextBold)
        canvas.drawText("${report.data.sampleDiameter} mm x ${report.data.sampleHeight} mm", col1 + 150f, currentY, paintTextNormal)
    }

    private fun drawChartPlaceholder(canvas: Canvas, topY: Float, width: Float) {
        val margin = 40f
        val graphLeft = margin + 45f
        val graphRight = margin + width - 10f
        val graphBottom = topY + GRAPH_HEIGHT
        val graphTop = topY + 25f

        paintTextTitle.textAlign = Paint.Align.CENTER
        canvas.drawText("FAILURE ENVELOPE (p-q Diagram)", margin + width / 2, topY + 12f, paintTextTitle)

        val graphRect = RectF(graphLeft, graphTop, graphRight, graphBottom)
        canvas.drawRect(graphRect, paintLine)
        
        // Placeholder text
        val paintCenter = Paint(paintTextBold).apply { textAlign = Paint.Align.CENTER }
        canvas.drawText("Mohr Circles / p-q Diagram Plot Area", graphRect.centerX(), graphRect.centerY(), paintCenter)
    }

    private fun drawSpecimensTable(canvas: Canvas, topY: Float, width: Float, report: TriaxialTestReport) {
        var currentY = topY
        val margin = 40f
        
        paintTextTitle.textAlign = Paint.Align.LEFT
        canvas.drawText("SPECIMEN DATA", margin, currentY, paintTextTitle)
        currentY += 20f

        val headerHeight = TABLE_HEADER_HEIGHT
        val rowHeight = TABLE_ROW_HEIGHT
        val colWidth = width / 3
        val colX = floatArrayOf(margin, margin + colWidth, margin + 2*colWidth, margin + width)

        // Header
        val headerRect = RectF(margin, currentY, margin + width, currentY + headerHeight)
        canvas.drawRect(headerRect, Paint().apply { color = Color.parseColor("#E0E0E0"); style = Paint.Style.FILL })
        canvas.drawRect(headerRect, paintLine)
        
        paintTextBold.textAlign = Paint.Align.CENTER
        canvas.drawText("Specimen No.", colX[0] + colWidth/2, currentY + 18f, paintTextBold)
        canvas.drawText("Confining Stress (kPa)", colX[1] + colWidth/2, currentY + 18f, paintTextBold)
        canvas.drawText("Deviator Stress (kPa)", colX[2] + colWidth/2, currentY + 18f, paintTextBold)
        
        canvas.drawLine(colX[1], currentY, colX[1], currentY + headerHeight, paintLine)
        canvas.drawLine(colX[2], currentY, colX[2], currentY + headerHeight, paintLine)
        
        currentY += headerHeight
        
        paintTextNormal.textAlign = Paint.Align.CENTER
        report.data.specimens.forEachIndexed { i, s ->
            val rowRect = RectF(margin, currentY, margin + width, currentY + rowHeight)
            if (i % 2 == 1) canvas.drawRect(rowRect, paintTableFillOdd)
            canvas.drawRect(rowRect, paintLine)
            
            canvas.drawText("Specimen ${s.id}", colX[0] + colWidth/2, currentY + 14f, paintTextNormal)
            canvas.drawText(s.confiningStress.ifEmpty{"-"}, colX[1] + colWidth/2, currentY + 14f, paintTextNormal)
            canvas.drawText(s.deviatorStress.ifEmpty{"-"}, colX[2] + colWidth/2, currentY + 14f, paintTextNormal)
            
            canvas.drawLine(colX[1], currentY, colX[1], currentY + rowHeight, paintLine)
            canvas.drawLine(colX[2], currentY, colX[2], currentY + rowHeight, paintLine)
            
            currentY += rowHeight
        }
    }
}
