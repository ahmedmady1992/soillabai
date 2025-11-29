package com.example.soillab.reports.engine.renderers

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import com.example.soillab.reports.engine.ReportStyle

data class ProctorReportData(val moisture: String, val density: String)

class ProctorReportRenderer(
    private val trials: List<ProctorReportData>,
    private val chartPoints: List<Pair<Float, Float>>,
    private val resultMdd: String,
    private val resultOmc: String
) : ReportRenderer {

    override fun draw(canvas: Canvas, contentRect: RectF, style: ReportStyle) {
        var y = contentRect.top + 20
        val rowH = 25f
        val colW = (contentRect.width() - 20) / 6
        var x = contentRect.left + 10

        // 1. ملخص النتائج (Result Box)
        drawCell(canvas, "Max Dry Density (MDD): $resultMdd", x, y - 15, contentRect.width()/2 - 10, 25f, true, style)
        drawCell(canvas, "Optimum Moisture (OMC): $resultOmc", contentRect.centerX(), y - 15, contentRect.width()/2 - 10, 25f, true, style)
        y += 35

        // 2. جدول المحاولات (Table)
        // الصف الأول: أرقام
        drawCell(canvas, "Trial No", x, y, colW*2, rowH, true, style)
        x += colW*2
        for(i in 1..4) {
            drawCell(canvas, "$i", x, y, colW, rowH, true, style)
            x += colW
        }
        y += rowH

        // الصف الثاني: الرطوبة
        x = contentRect.left + 10
        drawCell(canvas, "Moisture Content %", x, y, colW*2, rowH, true, style)
        x += colW*2
        trials.forEach {
            drawCell(canvas, it.moisture, x, y, colW, rowH, false, style)
            x += colW
        }
        // ملء الفارغ
        for(i in trials.size until 4) {
            drawCell(canvas, "-", x, y, colW, rowH, false, style)
            x += colW
        }
        y += rowH

        // الصف الثالث: الكثافة
        x = contentRect.left + 10
        drawCell(canvas, "Dry Density", x, y, colW*2, rowH, true, style)
        x += colW*2
        trials.forEach {
            drawCell(canvas, it.density, x, y, colW, rowH, false, style)
            x += colW
        }
        for(i in trials.size until 4) {
            drawCell(canvas, "-", x, y, colW, rowH, false, style)
            x += colW
        }
        y += rowH + 20

        // 3. الرسم البياني (Chart)
        val chartRect = RectF(contentRect.left + 50, y, contentRect.right - 20, contentRect.bottom - 30)

        // رسم المحاور والشبكة (نسخة مبسطة هنا، يمكن نقلها لـ Utils مشترك)
        canvas.drawRect(chartRect, style.borderPaint)
        // ... (رسم الشبكة كما في SieveRenderer) ...

        // رسم العناوين
        val p = style.boldTextPaint
        canvas.drawText("Moisture Content (%)", chartRect.centerX(), chartRect.bottom + 15, p)
        canvas.save()
        canvas.rotate(-90f, chartRect.left - 15, chartRect.centerY())
        canvas.drawText("Dry Density (g/cm3)", chartRect.left - 15, chartRect.centerY(), p)
        canvas.restore()

        // رسم المنحنى
        if (chartPoints.isNotEmpty()) {
            val path = Path()
            val startX = chartRect.left + chartPoints[0].first * chartRect.width()
            val startY = chartRect.bottom - chartPoints[0].second * chartRect.height()
            path.moveTo(startX, startY)

            for(i in 1 until chartPoints.size) {
                val pointX = chartRect.left + chartPoints[i].first * chartRect.width()
                val pointY = chartRect.bottom - chartPoints[i].second * chartRect.height()
                path.lineTo(pointX, pointY)
                canvas.drawCircle(pointX, pointY, 3f, style.chartPointPaint)
            }
            canvas.drawPath(path, style.chartLinePaint) // الأحمر (أو حسب الستايل)
        }
    }

    private fun drawCell(c: Canvas, text: String, x: Float, y: Float, w: Float, h: Float, isHeader: Boolean, style: ReportStyle) {
        val r = RectF(x, y, x + w, y + h)
        if (isHeader) c.drawRect(r, style.headerFillPaint)
        c.drawRect(r, style.borderPaint)
        val pText = if (isHeader) style.boldTextPaint else style.textPaint
        c.drawText(text, r.centerX(), r.centerY() + 4, pText)
    }
}