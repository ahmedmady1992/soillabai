package com.example.soillab.sieveanalysis.report

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import com.example.soillab.reports.engine.ReportStyle
import com.example.soillab.reports.engine.renderers.ReportRenderer
import kotlin.math.log10

// ==========================================
// 📦 نماذج البيانات الخاصة بالتقرير (Payload)
// ==========================================

data class SieveReportPayload(
    val projectInfo: Map<String, String>,      // معلومات المشروع (اسم، رقم العينة، الخ)
    val tableData: List<SieveReportData>,      // صفوف جدول النتائج
    val chartPoints: List<Pair<Double, Double>>, // نقاط الرسم البياني (فتحة، نسبة مار)
    val classification: String,                // نص التصنيف (AASHTO/USCS)
    val remarks: String,                       // ملاحظات إضافية
    val labels: SieveReportLabels,             // النصوص الثابتة (للتطويع اللغوي)
    val specLimits: List<SpecLimitPoint>? = null // حدود المواصفة (اختياري)
)

data class SpecLimitPoint(val size: Double, val min: Float, val max: Float)

data class SieveReportLabels(
    val sizeHeader: String,
    val retHeader: String,
    val passHeader: String,
    val xAxis: String,
    val yAxis: String,
    val classTitle: String,
    val remarksTitle: String
)

data class SieveReportData(
    val size: String,
    val sizeVal: Double,
    val ret: String,
    val pass: String,
    val spec: String
)

// ==========================================
// 🎨 الرسام (Renderer)
// ==========================================

class SieveReportRenderer(private val payload: SieveReportPayload) : ReportRenderer {

    // إعدادات الرسم البياني (Semi-Log)
    private val minSize = 0.001
    private val maxSize = 100.0

    // المناخل القياسية التي سنعرضها على محور X
    private val standardSieveLabels = listOf(
        Pair("No.200", 0.075),
        Pair("No.100", 0.150),
        Pair("No.40", 0.425),
        Pair("No.10", 2.00),
        Pair("No.4", 4.75),
        Pair("3/8\"", 9.5),
        Pair("3/4\"", 19.0),
        Pair("1\"", 25.0),
        Pair("1.5\"", 37.5),
        Pair("2\"", 50.0),
        Pair("3\"", 75.0)
    )

    override fun draw(canvas: Canvas, contentRect: RectF, reportStyle: ReportStyle) {
        // --- 1. تجهيز الأقلام (Paints) ---
        val majorGridPaint = Paint().apply {
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
            color = Color.DKGRAY
            alpha = 100
        }
        val minorGridPaint = Paint().apply {
            style = Paint.Style.STROKE
            strokeWidth = 0.4f
            color = Color.LTGRAY
            alpha = 80
        }
        val axisTextPaint = Paint(reportStyle.textPaint).apply {
            textSize = 7f
            textAlign = Paint.Align.CENTER
            color = Color.DKGRAY
        }
        val sieveLabelPaint = Paint(reportStyle.boldTextPaint).apply {
            textSize = 6f
            textAlign = Paint.Align.LEFT
            color = Color.BLACK
        }
        val labelTextPaint = Paint(reportStyle.boldTextPaint).apply {
            textSize = 9f
            textAlign = Paint.Align.CENTER
        }
        val curvePaint = Paint().apply {
            color = Color.parseColor("#1976D2") // أزرق محترف
            strokeWidth = 1.8f
            style = Paint.Style.STROKE
            isAntiAlias = true
            strokeJoin = Paint.Join.ROUND
            strokeCap = Paint.Cap.ROUND
        }
        val specPaint = Paint().apply {
            color = Color.RED
            strokeWidth = 1.2f
            style = Paint.Style.STROKE
            pathEffect = DashPathEffect(floatArrayOf(5f, 5f), 0f) // خط متقطع
            isAntiAlias = true
        }
        val pointPaint = Paint().apply {
            color = Color.parseColor("#D32F2F")
            style = Paint.Style.FILL
            isAntiAlias = true
        }
        val borderPaint = Paint().apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.0f
            color = Color.BLACK
        }

        // --- 2. تخطيط الصفحة (Layout) ---
        val headerHeight = 110f
        val footerHeight = 80f
        val spacing = 15f

        // منطقة معلومات المشروع
        val headerRect = RectF(contentRect.left, contentRect.top, contentRect.right, contentRect.top + headerHeight)
        drawProjectInfoTable(canvas, headerRect, payload.projectInfo, reportStyle)

        val bodyTop = headerRect.bottom + spacing
        val bodyBottom = contentRect.bottom - footerHeight - spacing

        // تقسيم العرض: 32% للجدول، الباقي للرسم البياني
        val tableWidth = contentRect.width() * 0.32f
        val chartRect = RectF(
            contentRect.left + tableWidth + 20f,
            bodyTop,
            contentRect.right,
            bodyBottom - 30f // ترك مساحة لتسمية المحور X
        )

        // رسم الجدول والرسم البياني
        drawResultsTable(canvas, contentRect.left, bodyTop, tableWidth, reportStyle)

        drawChartWithSpecs(
            canvas, chartRect, payload.chartPoints, payload.specLimits,
            majorGridPaint, minorGridPaint, borderPaint, axisTextPaint,
            sieveLabelPaint, labelTextPaint, curvePaint, specPaint, pointPaint
        )

        // منطقة التصنيف والملاحظات (Footer)
        val footerRect = RectF(contentRect.left, contentRect.bottom - footerHeight, contentRect.right, contentRect.bottom)
        drawClassificationBox(canvas, footerRect, reportStyle)
    }

    private fun drawChartWithSpecs(
        canvas: Canvas, rect: RectF, points: List<Pair<Double, Double>>,
        specLimits: List<SpecLimitPoint>?, majorGrid: Paint, minorGrid: Paint,
        borderPaint: Paint, textPaint: Paint, sieveLabelPaint: Paint,
        labelPaint: Paint, curvePaint: Paint, specPaint: Paint, pointPaint: Paint
    ) {
        // الخلفية والحدود
        canvas.drawRect(rect, Paint().apply { color = Color.WHITE; style = Paint.Style.FILL })
        canvas.drawRect(rect, borderPaint)

        val logMin = log10(minSize)
        val logMax = log10(maxSize)
        val chartWidth = rect.width()
        val chartHeight = rect.height()

        // --- رسم الشبكة (Grid) ---
        val cycles = listOf(0.001, 0.01, 0.1, 1.0, 10.0)

        // الشبكة الرأسية (X-Axis Log Scale)
        cycles.forEach { base ->
            for (i in 1..9) {
                val value = base * i
                if (value > maxSize) break

                val xPos = rect.left + ((log10(value) - logMin) / (logMax - logMin) * chartWidth).toFloat()
                val isMajor = (i == 1) // خطوط الدورات الرئيسية (0.1, 1, 10...)

                canvas.drawLine(xPos, rect.top, xPos, rect.bottom, if (isMajor) majorGrid else minorGrid)

                if (isMajor) {
                    canvas.drawText(formatLogLabel(value), xPos, rect.top - 4f, textPaint)
                    // "Tick" صغير في الأعلى
                    canvas.drawLine(xPos, rect.top, xPos, rect.top - 3f, borderPaint)
                }
            }
        }
        // رسم علامة الـ 100 الأخيرة
        canvas.drawText("100", rect.right, rect.top - 4f, textPaint)

        // تسميات المناخل القياسية في الأسفل
        standardSieveLabels.forEach { (name, size) ->
            if (size in minSize..maxSize) {
                val xPos = rect.left + ((log10(size) - logMin) / (logMax - logMin) * chartWidth).toFloat()
                // خط صغير للدلالة
                canvas.drawLine(xPos, rect.bottom, xPos, rect.bottom + 4f, borderPaint)
                // رسم النص مائلاً لتوفير المساحة
                canvas.save()
                canvas.rotate(-45f, xPos, rect.bottom + 8f)
                canvas.drawText(name, xPos, rect.bottom + 8f, sieveLabelPaint)
                canvas.restore()
            }
        }

        // الشبكة الأفقية (Y-Axis Linear 0-100)
        for (i in 0..100 step 10) {
            val yPos = rect.bottom - (i / 100f * chartHeight)
            canvas.drawLine(rect.left, yPos, rect.right, yPos, if (i % 50 == 0) majorGrid else minorGrid)

            if (i % 20 == 0) { // الأرقام كل 20%
                canvas.drawText(i.toString(), rect.left - 4f, yPos + 3f, Paint(textPaint).apply { textAlign = Paint.Align.RIGHT })
                canvas.drawText(i.toString(), rect.right + 4f, yPos + 3f, Paint(textPaint).apply { textAlign = Paint.Align.LEFT })
            }
        }

        // عناوين المحاور
        canvas.drawText(payload.labels.xAxis, rect.centerX(), rect.bottom + 35f, labelPaint)
        canvas.save()
        canvas.rotate(-90f, rect.left - 20f, rect.centerY())
        canvas.drawText(payload.labels.yAxis, rect.left - 20f, rect.centerY(), labelPaint)
        canvas.restore()

        // --- رسم حدود المواصفات (Spec Limits) ---
        if (specLimits != null && specLimits.isNotEmpty()) {
            val minPath = Path()
            val maxPath = Path()
            var first = true

            specLimits.sortedBy { it.size }.forEach { p ->
                if (p.size in minSize..maxSize) {
                    val x = rect.left + ((log10(p.size) - logMin) / (logMax - logMin) * chartWidth).toFloat()
                    val yMin = rect.bottom - (p.min / 100f * chartHeight)
                    val yMax = rect.bottom - (p.max / 100f * chartHeight)

                    if (first) {
                        minPath.moveTo(x, yMin)
                        maxPath.moveTo(x, yMax)
                        first = false
                    } else {
                        minPath.lineTo(x, yMin)
                        maxPath.lineTo(x, yMax)
                    }
                }
            }
            canvas.drawPath(minPath, specPaint)
            canvas.drawPath(maxPath, specPaint)
        }

        // --- رسم منحنى التدرج (Gradation Curve) ---
        if (points.isNotEmpty()) {
            val path = Path()
            var hasPoint = false

            points.filter { it.first in minSize..maxSize }.sortedBy { it.first }.forEach { point ->
                val x = rect.left + ((log10(point.first) - logMin) / (logMax - logMin) * chartWidth).toFloat()
                val y = rect.bottom - (point.second.toFloat() / 100f * chartHeight)

                if (!hasPoint) {
                    path.moveTo(x, y)
                    hasPoint = true
                } else {
                    path.lineTo(x, y)
                }
                // رسم نقطة صغيرة
                canvas.drawCircle(x, y, 2.5f, pointPaint)
            }
            canvas.drawPath(path, curvePaint)
        }
    }

    private fun formatLogLabel(value: Double): String = when {
        value >= 100 -> "100"
        value >= 10 -> "10"
        value >= 1 -> "1"
        value >= 0.1 -> "0.1"
        else -> "0.01"
    }

    private fun drawProjectInfoTable(c: Canvas, r: RectF, info: Map<String, String>, reportStyle: ReportStyle) {
        c.drawRect(r, reportStyle.borderPaint)
        val rows = 4
        val rowHeight = r.height() / rows
        val col1Width = r.width() * 0.15f
        val col2Width = r.width() * 0.35f
        val col3Width = r.width() * 0.15f

        var currentY = r.top
        val pLabel = Paint(reportStyle.boldTextPaint).apply { textAlign = Paint.Align.LEFT; textSize = 8f }
        val pValue = Paint(reportStyle.textPaint).apply { textAlign = Paint.Align.LEFT; textSize = 8f }

        val keys = info.keys.toList()
        for (i in 0 until rows) {
            val yText = currentY + rowHeight/2 + 3f

            // العمود الأيسر
            if (i < keys.size) {
                val k = keys[i]
                c.drawText("$k:", r.left + 5f, yText, pLabel)
                c.drawText(info[k] ?: "", r.left + col1Width, yText, pValue)
            }

            // العمود الأيمن
            val rightIndex = i + rows
            if (rightIndex < keys.size) {
                val k = keys[rightIndex]
                c.drawText("$k:", r.left + col1Width + col2Width + 5f, yText, pLabel)
                c.drawText(info[k] ?: "", r.left + col1Width + col2Width + col3Width, yText, pValue)
            }

            if (i < rows - 1) {
                c.drawLine(r.left, currentY + rowHeight, r.right, currentY + rowHeight, reportStyle.thinBorderPaint)
            }
            currentY += rowHeight
        }
    }

    private fun drawResultsTable(canvas: Canvas, startX: Float, startY: Float, width: Float, reportStyle: ReportStyle) {
        val headers = listOf(payload.labels.sizeHeader, payload.labels.retHeader, payload.labels.passHeader)
        val colW = width / 3
        var y = startY
        var x = startX

        // Header
        headers.forEach { h ->
            drawCell(canvas, h, x, y, colW, 20f, true, reportStyle)
            x += colW
        }
        y += 20f

        // Rows
        payload.tableData.forEach { row ->
            x = startX
            val cells = listOf(row.size, row.ret.replace("-", ""), row.pass)
            cells.forEach { cell ->
                drawCell(canvas, cell, x, y, colW, 16f, false, reportStyle)
                x += colW
            }
            y += 16f
        }
        // إغلاق الجدول من الأسفل
        canvas.drawLine(startX, y, startX + width, y, reportStyle.borderPaint)
    }

    private fun drawClassificationBox(c: Canvas, r: RectF, reportStyle: ReportStyle) {
        c.drawRect(r, reportStyle.borderPaint)

        // خط فاصل عمودي
        val midX = r.centerX()
        c.drawLine(midX, r.top, midX, r.bottom, reportStyle.borderPaint)

        val headerP = Paint(reportStyle.boldTextPaint).apply { textAlign = Paint.Align.LEFT; textSize = 9f; color = Color.DKGRAY }
        val textP = Paint(reportStyle.textPaint).apply { textAlign = Paint.Align.LEFT; textSize = 9f }

        // القسم الأيسر: التصنيف
        c.drawText(payload.labels.classTitle, r.left + 10f, r.top + 15f, headerP)
        val classLines = payload.classification.split("\n")
        var yC = r.top + 35f
        classLines.forEach { line ->
            c.drawText(line, r.left + 10f, yC, textP)
            yC += 15f
        }

        // القسم الأيمن: الملاحظات
        c.drawText(payload.labels.remarksTitle, midX + 10f, r.top + 15f, headerP)
        c.drawText(payload.remarks, midX + 10f, r.top + 35f, textP)
    }

    private fun drawCell(c: Canvas, text: String, x: Float, y: Float, w: Float, h: Float, isHeader: Boolean, reportStyle: ReportStyle) {
        val r = RectF(x, y, x + w, y + h)
        if (isHeader) {
            c.drawRect(r, Paint().apply { color = Color.parseColor("#EEEEEE"); style = Paint.Style.FILL })
        }
        c.drawRect(r, reportStyle.thinBorderPaint)

        val paint = if (isHeader) reportStyle.boldTextPaint else reportStyle.textPaint
        val textY = y + (h / 2) - ((paint.descent() - paint.ascent()) / 2) - paint.ascent()

        c.drawText(text, x + w / 2, textY, paint)
    }
}