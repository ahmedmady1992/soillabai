package com.example.soillab.sieveanalysis.report

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import com.example.soillab.reports.engine.ReportStyle
import com.example.soillab.reports.engine.renderers.ReportRenderer

// نموذج بيانات بسيط للسطر في التقرير
data class SieveReportData(
    val size: String,
    val ret: String,
    val pass: String,
    val spec: String
)

/**
 * كلاس مستقل لرسم تقرير التدرج الحبيبي (Sieve Analysis).
 * يوضع في باكدج الاختبار لسهولة التعديل.
 */
class SieveReportRenderer(
    private val tableData: List<SieveReportData>,
    private val chartPoints: List<Pair<Float, Float>>
) : ReportRenderer {

    override fun draw(canvas: Canvas, contentRect: RectF, style: ReportStyle) {
        // تقسيم الصفحة: جدول (40%) - رسم بياني (60%)
        val tableWidth = contentRect.width() * 0.40f
        val chartRect = RectF(
            contentRect.left + tableWidth + 20,
            contentRect.top + 20,
            contentRect.right - 10,
            contentRect.bottom - 40
        )

        // 1. رسم الجدول (Table)
        drawTable(canvas, contentRect.left, contentRect.top + 10, tableWidth, style)

        // 2. رسم المخطط (Chart)
        drawChart(canvas, chartRect, style)
    }

    private fun drawTable(canvas: Canvas, startX: Float, startY: Float, width: Float, style: ReportStyle) {
        val headers = listOf("Size (mm)", "% Ret", "% Pass", "Spec")
        val colW = width / 4
        var y = startY
        val rowH = 18f

        // Header
        var x = startX
        headers.forEach { h ->
            drawCell(canvas, h, x, y, colW, 25f, true, style)
            x += colW
        }
        y += 25f

        // Rows
        tableData.forEach { row ->
            x = startX
            val cells = listOf(row.size, row.ret, row.pass, row.spec)
            cells.forEach { cell ->
                drawCell(canvas, cell, x, y, colW, rowH, false, style)
                x += colW
            }
            y += rowH
        }
    }

    private fun drawChart(canvas: Canvas, rect: RectF, style: ReportStyle) {
        // الإطار
        canvas.drawRect(rect, style.borderPaint)

        // الشبكة (Grid) - لوغاريتمية مبسطة
        for (i in 1..9) {
            val x = rect.left + (rect.width() / 10f * i)
            val y = rect.bottom - (rect.height() / 10f * i)
            canvas.drawLine(x, rect.top, x, rect.bottom, style.gridPaint)
            canvas.drawLine(rect.left, y, rect.right, y, style.gridPaint)
        }

        // العناوين
        canvas.drawText("Grain Size (mm) [Log Scale]", rect.centerX(), rect.bottom + 15, style.boldTextPaint)
        canvas.save()
        canvas.rotate(-90f, rect.left - 15, rect.centerY())
        canvas.drawText("Percent Passing (%)", rect.left - 15, rect.centerY(), style.boldTextPaint)
        canvas.restore()

        // رسم المنحنى (Curve)
        if (chartPoints.isNotEmpty()) {
            val path = Path()
            // النقاط تأتي مطبعة (0..1)
            val startX = rect.left + chartPoints[0].first * rect.width()
            val startY = rect.bottom - chartPoints[0].second * rect.height()
            path.moveTo(startX, startY)

            for (i in 1 until chartPoints.size) {
                val px = rect.left + chartPoints[i].first * rect.width()
                val py = rect.bottom - chartPoints[i].second * rect.height()
                path.lineTo(px, py)
                canvas.drawCircle(px, py, 3f, style.chartPointPaint)
            }
            canvas.drawPath(path, style.chartLinePaint)
        }
    }

    private fun drawCell(c: Canvas, text: String, x: Float, y: Float, w: Float, h: Float, isHeader: Boolean, style: ReportStyle) {
        val r = RectF(x, y, x + w, y + h)
        if (isHeader) c.drawRect(r, style.headerFillPaint)
        c.drawRect(r, style.borderPaint)

        // ضبط النص في المنتصف (استخدام textPaint من الستايل الموحد)
        val paint = if (isHeader) style.boldTextPaint else style.textPaint
        val fontHeight = paint.descent() - paint.ascent()
        val textY = y + (h / 2) - (fontHeight / 2) - paint.ascent()

        c.drawText(text, x + w / 2, textY, paint)
    }
}