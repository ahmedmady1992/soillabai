package com.example.soillab.reports.engine.renderers

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.pdf.PdfDocument
import com.example.soillab.data.Borehole
import com.example.soillab.data.Project
import com.example.soillab.data.TestInfo
import com.example.soillab.reports.engine.ReportStyle
import com.example.soillab.reports.settings.OrganizationProfile
import com.example.soillab.sieveanalysis.SieveCalculationResult
import com.example.soillab.sieveanalysis.SieveSpecification
import kotlin.math.log10
import kotlin.math.pow

/**
 * الرسام الخاص بتقرير تحليل التدرج الحبيبي.
 * يقوم بتحويل البيانات الرقمية إلى جدول ومنحنى بياني احترافي على ورقة PDF.
 */
class SieveReportRenderer {

    fun render(
        page: PdfDocument.Page,
        project: Project,
        borehole: Borehole,
        testInfo: TestInfo,
        result: SieveCalculationResult,
        profile: OrganizationProfile,
        spec: SieveSpecification?
    ) {
        val canvas = page.canvas
        val width = page.info.pageWidth
        val height = page.info.pageHeight
        val margin = 40f

        val paint = Paint()
        val titlePaint = Paint().apply {
            isFakeBoldText = true
            textSize = 14f
            color = Color.BLACK
        }
        val textPaint = Paint().apply {
            textSize = 10f
            color = Color.BLACK
        }

        // 1. Draw Header
        drawHeader(canvas, width, margin, project, borehole, testInfo, profile, paint)

        // 2. Draw Table (Left Side)
        val tableTop = 180f
        val tableWidth = (width / 2f) - margin - 10f
        drawSieveTable(canvas, margin, tableTop, tableWidth, result, paint, textPaint)

        // 3. Draw Graph (Right Side)
        val graphLeft = (width / 2f) + 10f
        val graphWidth = (width / 2f) - margin - 10f
        val graphHeight = 250f
        drawSieveGraph(canvas, graphLeft, tableTop, graphWidth, graphHeight, result, spec, paint)

        // 4. Draw Results Summary (Bottom)
        val summaryTop = tableTop + graphHeight + 40f
        drawResultsSummary(canvas, margin, summaryTop, width - 2 * margin, result, paint, titlePaint, textPaint)
    }

    private fun drawHeader(
        c: Canvas, w: Int, margin: Float,
        project: Project, borehole: Borehole, info: TestInfo,
        profile: OrganizationProfile, p: Paint
    ) {
        val headerPaint = Paint().apply { textSize = 18f; isFakeBoldText = true; textAlign = Paint.Align.CENTER }

        // 🟢 تصحيح: استخدام contractorName أو reportMainTitle بدلاً من name غير الموجود
        // يمكنك تغيير contractorName إلى clientName حسب الجهة التي تريد إظهارها في المنتصف
        val headerText = if (profile.contractorName.isNotEmpty()) profile.contractorName else "SOIL LAB REPORT"
        c.drawText(headerText, w / 2f, margin + 20f, headerPaint)

        val subPaint = Paint().apply { textSize = 12f; textAlign = Paint.Align.LEFT }
        c.drawText("Project: ${project.name}", margin, margin + 50f, subPaint)
        c.drawText("Borehole: ${borehole.name}", margin, margin + 65f, subPaint)
        c.drawText("Sample No: ${info.sampleNo}", margin, margin + 80f, subPaint)
        c.drawText("Depth: ${info.depth} m", w / 2f, margin + 80f, subPaint)
        c.drawText("Date: ${java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.US).format(java.util.Date())}", w - margin - 100f, margin + 50f, subPaint)

        // Line under header
        p.strokeWidth = 2f
        c.drawLine(margin, margin + 90f, w - margin, margin + 90f, p)
    }

    private fun drawSieveTable(
        c: Canvas, x: Float, y: Float, w: Float,
        res: SieveCalculationResult, linePaint: Paint, textPaint: Paint
    ) {
        val rowHeight = 20f
        val col1 = x
        val col2 = x + w * 0.4f
        val col3 = x + w * 0.7f

        // Header
        val headerPaint = Paint(textPaint).apply { isFakeBoldText = true; color = Color.DKGRAY }
        c.drawText("Sieve Size", col1 + 5, y + 14, headerPaint)
        c.drawText("Retained (g)", col2 + 5, y + 14, headerPaint)
        c.drawText("% Passing", col3 + 5, y + 14, headerPaint)

        linePaint.style = Paint.Style.STROKE
        linePaint.strokeWidth = 1f
        c.drawRect(x, y, x + w, y + rowHeight, linePaint)

        // Rows
        var currentY = y + rowHeight
        res.sieves.forEach { sieve ->
            if (!sieve.isPan && sieve.retainedWeight.isEmpty() && sieve.percentPassing == 0.0) return@forEach

            c.drawText(sieve.name, col1 + 5, currentY + 14, textPaint)
            c.drawText(sieve.retainedWeight.ifEmpty { "0" }, col2 + 5, currentY + 14, textPaint)
            c.drawText(String.format("%.1f", sieve.percentPassing), col3 + 5, currentY + 14, textPaint)

            c.drawRect(x, currentY, x + w, currentY + rowHeight, linePaint)
            currentY += rowHeight
        }

        // Total Weight Row
        c.drawText("Total Weight: ${String.format("%.1f", res.totalWeightOriginal)} g", x, currentY + 20, textPaint)
    }

    private fun drawSieveGraph(
        c: Canvas, x: Float, y: Float, w: Float, h: Float,
        res: SieveCalculationResult, spec: SieveSpecification?, paint: Paint
    ) {
        // Draw Box
        paint.style = Paint.Style.STROKE
        paint.color = Color.BLACK
        paint.strokeWidth = 2f
        c.drawRect(x, y, x + w, y + h, paint)

        // Log Scale Setup (X: 100 -> 0.01)
        val maxLog = 2.0 // 100
        val minLog = -2.0 // 0.01
        val logRange = maxLog - minLog

        fun getX(sizeMm: Double): Float {
            if (sizeMm <= 0.01) return x + w
            val logVal = log10(sizeMm)
            val fraction = (logVal - minLog) / logRange
            return x + w * (1 - fraction.toFloat())
        }

        fun getY(percent: Double): Float {
            return y + h * (1 - (percent / 100.0).toFloat())
        }

        // Draw Grid Lines
        paint.strokeWidth = 0.5f
        paint.color = Color.LTGRAY
        val textP = Paint().apply { textSize = 8f; color = Color.DKGRAY; textAlign = Paint.Align.CENTER }

        val majorTicks = listOf(100.0, 10.0, 1.0, 0.1, 0.01)
        majorTicks.forEach { tick ->
            val tickX = getX(tick)
            if (tickX >= x && tickX <= x + w) {
                c.drawLine(tickX, y, tickX, y + h, paint)
                c.drawText(if(tick >= 1) tick.toInt().toString() else tick.toString(), tickX, y + h + 10, textP)
            }
        }

        // Y Axis Grid
        for (i in 0..100 step 20) {
            val tickY = getY(i.toDouble())
            c.drawLine(x, tickY, x + w, tickY, paint)
            c.drawText(i.toString(), x - 10, tickY + 3, textP)
        }

        // Plot Curve
        val validPoints = res.sieves.filter { !it.isPan && it.percentPassing >= 0 && it.retainedWeight.isNotEmpty() }.sortedByDescending { it.sizeMm }
        if (validPoints.isNotEmpty()) {
            val pathPaint = Paint().apply {
                style = Paint.Style.STROKE
                strokeWidth = 2f
                color = Color.BLUE
                isAntiAlias = true
            }

            val pathX = FloatArray(validPoints.size)
            val pathY = FloatArray(validPoints.size)

            validPoints.forEachIndexed { i, s ->
                pathX[i] = getX(s.sizeMm)
                pathY[i] = getY(s.percentPassing)

                val pointPaint = Paint().apply { color = Color.BLUE; style = Paint.Style.FILL }
                if (pathX[i] >= x && pathX[i] <= x + w && pathY[i] >= y && pathY[i] <= y + h) {
                    c.drawCircle(pathX[i], pathY[i], 3f, pointPaint)
                }

                if (i > 0) {
                    c.drawLine(pathX[i-1], pathY[i-1], pathX[i], pathY[i], pathPaint)
                }
            }
        }

        // Spec Bounds
        spec?.limits?.let { limits ->
            val specPaint = Paint().apply {
                style = Paint.Style.STROKE
                strokeWidth = 1.5f
                color = Color.RED
                pathEffect = android.graphics.DashPathEffect(floatArrayOf(5f, 5f), 0f)
            }
            limits.sortedByDescending { it.sizeMm }.forEach { l ->
                val px = getX(l.sizeMm)
                val pyMin = getY(l.minPassing)
                val pyMax = getY(l.maxPassing)

                if (px in x..(x + w)) {
                    // Draw little markers for min/max
                    c.drawLine(px - 2, pyMin, px + 2, pyMin, specPaint)
                    c.drawLine(px - 2, pyMax, px + 2, pyMax, specPaint)
                }
            }
        }
    }

    private fun drawResultsSummary(
        c: Canvas, x: Float, y: Float, w: Float,
        res: SieveCalculationResult, linePaint: Paint, titleP: Paint, textP: Paint
    ) {
        val boxHeight = 100f
        linePaint.style = Paint.Style.STROKE
        linePaint.color = Color.BLACK
        c.drawRect(x, y, x + w, y + boxHeight, linePaint)

        c.drawText("Final Results & Classification", x + 10, y + 20, titleP)

        val col2X = x + w / 2f

        c.drawText("Gravel: ${String.format("%.1f", res.percentGravel)}%", x + 10, y + 45, textP)
        c.drawText("Sand: ${String.format("%.1f", res.percentSand)}%", x + 10, y + 65, textP)
        c.drawText("Fines: ${String.format("%.1f", res.percentFines)}%", x + 10, y + 85, textP)

        c.drawText("USCS: ${res.classification?.uscs?.groupSymbol} - ${res.classification?.uscs?.groupNameFallback}", col2X, y + 45, textP)

        val aashtoName = res.classification?.aashto?.groupName ?: "N/A"
        val gi = res.classification?.aashto?.groupIndex?.toInt() ?: 0
        c.drawText("AASHTO: $aashtoName ($gi)", col2X, y + 65, textP)

        val params = "D10: ${format(res.d10)} | D30: ${format(res.d30)} | D60: ${format(res.d60)} | Cu: ${format(res.cu)} | Cc: ${format(res.cc)}"
        c.drawText(params, x + 10, y + boxHeight + 20, textP)
    }

    private fun format(v: Double?) = if (v != null) String.format("%.2f", v) else "-"
}