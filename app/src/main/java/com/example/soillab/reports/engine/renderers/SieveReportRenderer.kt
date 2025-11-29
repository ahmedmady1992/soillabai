package com.example.soillab.reports.engine.renderers

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.soillab.data.Borehole
import com.example.soillab.data.Project
import com.example.soillab.data.TestInfo
import com.example.soillab.reports.engine.ReportStyle
import com.example.soillab.reports.settings.OrganizationProfile
import com.example.soillab.sieveanalysis.SieveCalculationResult
import com.example.soillab.sieveanalysis.SieveSpecification
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.log10

/**
 * راسم تقرير التدرج الحبيبي - الإصدار الاحترافي (نسخة المهندس أحمد)
 * المميزات: عدم تداخل، تنسيق مركزي، شبكة لوغاريتمية دقيقة.
 */
class SieveReportRenderer {

    // ثوابت التنسيق الداخلي
    private val TABLE_WIDTH_PERCENT = 0.90f // عرض الجدول والرسم 90% من الصفحة
    private val GAP = 15f // مسافة قياسية بين العناصر

    fun render(
        page: PdfDocument.Page,
        project: Project,
        borehole: Borehole,
        testInfo: TestInfo,
        result: SieveCalculationResult,
        profile: OrganizationProfile,
        spec: SieveSpecification?
    ) {
        val c = page.canvas
        val w = page.info.pageWidth.toFloat()
        val h = page.info.pageHeight.toFloat()
        val m = ReportStyle.MARGIN // هامش الصفحة الخارجي

        // 1. رسم الإطار الخارجي للصفحة (Frame)
        c.drawRect(m, m, w - m, h - m, ReportStyle.borderPaint)

        // 2. الهيدر (Header) - ارتفاع ثابت
        val headerHeight = 110f
        val headerRect = RectF(m, m, w - m, m + headerHeight)
        drawHeader(c, headerRect, project, borehole, testInfo, profile)

        // 3. الفوتر (Footer) - ارتفاع ثابت
        val footerHeight = 60f
        val footerRect = RectF(m, h - m - footerHeight, w - m, h - m)
        drawFooter(c, footerRect, profile)

        // --- المنطقة الوسطى (Content Area) ---
        // نحسب المساحة المتبقية بدقة لمنع التداخل
        val contentTop = headerRect.bottom + GAP
        val contentBottom = footerRect.top - GAP

        // عرض المحتوى الموحد (الجدول والرسم)
        val contentWidth = (w - 2 * m) * TABLE_WIDTH_PERCENT
        val contentX = m + ((w - 2 * m) - contentWidth) / 2 // توسيط أفقي

        // أ) رسم الجدول (Table)
        // الدالة ترجع الإحداثي السفلي الفعلي للجدول
        val tableBottomY = drawSieveTable(c, contentX, contentTop, contentWidth, result, spec)

        // ب) رسم مربع الملخص (Summary) أسفل الجدول مباشرة
        val summaryHeight = 45f
        val summaryRect = RectF(contentX, tableBottomY + GAP/2, contentX + contentWidth, tableBottomY + GAP/2 + summaryHeight)
        drawSummaryBox(c, summaryRect, result)

        // ج) الرسم البياني (Graph)
        // يأخذ كل المساحة المتبقية حتى الفوتر
        val graphTop = summaryRect.bottom + GAP + 10f // مسافة إضافية قليلاً قبل الرسم
        val graphHeight = contentBottom - graphTop

        // شرط: نرسم فقط إذا توفرت مساحة معقولة (أكثر من 150 بكسل)
        if (graphHeight > 150f) {
            val graphRect = RectF(contentX, graphTop, contentX + contentWidth, contentBottom)
            drawSemiLogGraph(c, graphRect, result, spec)
        }
    }

    // ========================================================================
    // 1. HEADER SECTION
    // ========================================================================
    private fun drawHeader(
        c: Canvas, rect: RectF,
        project: Project, borehole: Borehole, info: TestInfo, profile: OrganizationProfile
    ) {
        val x = rect.left
        val y = rect.top
        val w = rect.width()
        val h = rect.height()

        val logoWidth = w * 0.22f // مساحة الشعار

        // خطوط تقسيم الهيدر الرأسية
        c.drawLine(x + logoWidth, y, x + logoWidth, y + h, ReportStyle.borderPaint)
        c.drawLine(x + w - logoWidth, y, x + w - logoWidth, y + h, ReportStyle.borderPaint)

        // 1. منطقة الشعار/الشركة (يسار)
        val logoPaint = Paint(ReportStyle.titlePaint).apply { textSize = 10f; color = Color.DKGRAY }
        // محاولة توسط النص في مربع الشعار
        drawCenteredText(c, profile.organizationName, x + logoWidth / 2, y + h / 2, logoPaint)

        // 2. العنوان الرئيسي (وسط)
        val titleCenter = x + w / 2
        c.drawText("PARTICLE SIZE DISTRIBUTION REPORT", titleCenter, y + 25f, ReportStyle.titlePaint)
        c.drawText("(SIEVE ANALYSIS - ASTM D422)", titleCenter, y + 45f, Paint(ReportStyle.titlePaint).apply { textSize = 10f })

        // خط أفقي تحت العنوان
        val infoLineY = y + 60f
        c.drawLine(x + logoWidth, infoLineY, x + w - logoWidth, infoLineY, ReportStyle.borderPaint)

        // 3. بيانات المشروع (وسط - أسفل العنوان)
        val pLabel = ReportStyle.headerLabelPaint
        val pVal = Paint(ReportStyle.headerValuePaint).apply { textSize = 8f } // تصغير الخط قليلاً للاحتواء

        val col1X = x + logoWidth + 5f
        val col2X = x + logoWidth + w * 0.3f // العمود الثاني في المنتصف

        // سطر 1
        c.drawText("Client:", col1X, infoLineY + 12f, pLabel)
        c.drawText(project.client, col1X + 30f, infoLineY + 12f, pVal)

        c.drawText("Project:", col2X, infoLineY + 12f, pLabel)
        c.drawText(project.name, col2X + 35f, infoLineY + 12f, pVal)

        // سطر 2
        c.drawText("Borehole:", col1X, infoLineY + 26f, pLabel)
        c.drawText(borehole.name, col1X + 35f, infoLineY + 26f, pVal)

        c.drawText("Sample:", col1X + 100f, infoLineY + 26f, pLabel)
        c.drawText(info.sampleNo, col1X + 130f, infoLineY + 26f, pVal)

        c.drawText("Depth:", col2X, infoLineY + 26f, pLabel)
        c.drawText("${info.depth} m", col2X + 30f, infoLineY + 26f, pVal)

        // 4. معلومات الوثيقة (يمين)
        val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val rightBoxX = x + w - logoWidth + 5f
        c.drawText("Date: $dateStr", rightBoxX, y + 20f, pVal)
        c.drawText("Test Method:", rightBoxX, y + 40f, pLabel)
        c.drawText("ASTM D422 / C136", rightBoxX, y + 52f, pVal)
    }

    // ========================================================================
    // 2. TABLE SECTION
    // ========================================================================
    private fun drawSieveTable(
        c: Canvas, x: Float, y: Float, width: Float,
        result: SieveCalculationResult, spec: SieveSpecification?
    ): Float {
        val headerH = 20f
        val rowH = 16f

        // خلفية وعناوين الجدول
        c.drawRect(x, y, x + width, y + headerH, ReportStyle.fillPaintPrimary)

        val colW = width / 4f
        val textY = y + 14f
        val headerPaint = ReportStyle.tableHeaderTextPaint

        c.drawText("Sieve Size (mm)", x + colW * 0.5f, textY, headerPaint)
        c.drawText("Retained (g)", x + colW * 1.5f, textY, headerPaint)
        c.drawText("% Passing", x + colW * 2.5f, textY, headerPaint)
        c.drawText("Specs Limits", x + colW * 3.5f, textY, headerPaint)

        var currentY = y + headerH

        // رسم الصفوف
        result.sieves.forEachIndexed { index, sieve ->
            // Zebra background
            if (index % 2 != 0) {
                c.drawRect(x, currentY, x + width, currentY + rowH, ReportStyle.fillPaintOddRow)
            }

            // Grid Lines (Vertical)
            for (i in 1..3) c.drawLine(x + colW * i, currentY, x + colW * i, currentY + rowH, ReportStyle.graphMinorGridPaint)

            // حدود خارجية للصف
            c.drawLine(x, currentY, x, currentY + rowH, ReportStyle.borderPaint) // Left
            c.drawLine(x + width, currentY, x + width, currentY + rowH, ReportStyle.borderPaint) // Right

            val cellY = currentY + 11f
            val cellPaint = ReportStyle.tableCellTextPaint

            // 1. Sieve Name
            c.drawText(sieve.name, x + colW * 0.5f, cellY, Paint(cellPaint).apply { typeface = Typeface.DEFAULT_BOLD })

            // 2. Retained
            c.drawText(sieve.retainedWeight.ifEmpty { "-" }, x + colW * 1.5f, cellY, cellPaint)

            // 3. Passing (مع التحقق من المواصفة)
            val passing = sieve.percentPassing
            val limit = spec?.limits?.find { kotlin.math.abs(it.sizeMm - sieve.sizeMm) < 0.001 }
            val isFail = limit?.let { passing < it.minPassing || passing > it.maxPassing } ?: false
            val passPaint = Paint(cellPaint).apply {
                if (isFail) { color = Color.RED; typeface = Typeface.DEFAULT_BOLD }
            }
            c.drawText(fmt(passing), x + colW * 2.5f, cellY, passPaint)

            // 4. Specs
            val specText = limit?.let { "${it.minPassing.toInt()}-${it.maxPassing.toInt()}" } ?: ""
            c.drawText(specText, x + colW * 3.5f, cellY, Paint(cellPaint).apply { color = Color.GRAY })

            currentY += rowH
        }

        // إغلاق الجدول من الأسفل
        c.drawLine(x, currentY, x + width, currentY, ReportStyle.borderPaint)

        // سطر الوزن الكلي (Total Weight) أسفل الجدول
        currentY += 16f
        c.drawText("Total Dry Weight: ${fmt(result.totalWeightOriginal)} g   |   Washed Loss: ${fmt(result.washLoss)} g", x, currentY, ReportStyle.headerValuePaint)

        return currentY + 5f // نرجع الإحداثي لنبدأ الرسم بعده
    }

    // ========================================================================
    // 3. SUMMARY BOX
    // ========================================================================
    private fun drawSummaryBox(c: Canvas, rect: RectF, res: SieveCalculationResult) {
        // Border
        c.drawRect(rect, ReportStyle.borderPaint)

        // Header Strip
        val headerH = 16f
        c.drawRect(rect.left, rect.top, rect.right, rect.top + headerH, ReportStyle.fillPaintAccent)
        c.drawLine(rect.left, rect.top + headerH, rect.right, rect.top + headerH, ReportStyle.borderPaint)

        c.drawText("CLASSIFICATION SUMMARY", rect.centerX(), rect.top + 12f, Paint(ReportStyle.headerValuePaint).apply { textAlign = Paint.Align.CENTER })

        // Data Cells
        val colW = rect.width() / 4f
        val valY = rect.top + headerH + 18f
        val lblP = Paint(ReportStyle.headerLabelPaint).apply { textAlign = Paint.Align.CENTER; color = Color.GRAY }
        val valP = Paint(ReportStyle.headerValuePaint).apply { textAlign = Paint.Align.CENTER; textSize = 10f }

        // Dividers
        for(i in 1..3) c.drawLine(rect.left + colW*i, rect.top + headerH, rect.left + colW*i, rect.bottom, ReportStyle.graphMinorGridPaint)

        // Values
        drawStackedText(c, "Gravel", "${fmt(res.percentGravel)}%", rect.left + colW*0.5f, valY, lblP, valP)
        drawStackedText(c, "Sand", "${fmt(res.percentSand)}%", rect.left + colW*1.5f, valY, lblP, valP)
        drawStackedText(c, "Fines", "${fmt(res.percentFines)}%", rect.left + colW*2.5f, valY, lblP, valP)

        val uscs = res.classification?.uscs?.groupSymbol ?: "-"
        val aashto = res.classification?.aashto?.groupName ?: "-"
        drawStackedText(c, "USCS / AASHTO", "$uscs / $aashto", rect.left + colW*3.5f, valY, lblP, valP)
    }

    private fun drawStackedText(c: Canvas, label: String, value: String, x: Float, y: Float, pLbl: Paint, pVal: Paint) {
        c.drawText(value, x, y, pVal)
        c.drawText(label, x, y - 12f, pLbl)
    }

    // ========================================================================
    // 4. SEMI-LOG GRAPH (The Professional Engine)
    // ========================================================================
    private fun drawSemiLogGraph(
        c: Canvas, rect: RectF,
        result: SieveCalculationResult, spec: SieveSpecification?
    ) {
        // حجز مساحة للتسميات (Labels) خارج صندوق الرسم الفعلي
        val axisLabelSpaceBottom = 25f
        val axisLabelSpaceLeft = 30f

        // صندوق الرسم الفعلي (الشبكة)
        val graphRect = RectF(
            rect.left + axisLabelSpaceLeft,
            rect.top + 10f, // مسافة علوية بسيطة
            rect.right - 10f, // مسافة يمنى بسيطة
            rect.bottom - axisLabelSpaceBottom
        )

        // رسم حدود الشبكة
        c.drawRect(graphRect, ReportStyle.graphAxisPaint)

        // Logarithmic Scale Logic: 0.01 to 100 mm
        val minLog = -2.0 // 10^-2 = 0.01
        val maxLog = 2.0  // 10^2 = 100
        val logRange = maxLog - minLog

        // دالة تحويل القطر (mm) إلى X
        fun getX(mm: Double): Float {
            if (mm <= 0.01) return graphRect.left
            val logVal = log10(mm)
            val ratio = (logVal - minLog) / logRange
            return (graphRect.left + graphRect.width() * ratio).toFloat()
        }

        // دالة تحويل النسبة (%) إلى Y
        fun getY(pct: Double): Float {
            return (graphRect.bottom - (pct / 100.0 * graphRect.height())).toFloat()
        }

        // --- 1. رسم الشبكة (Grid) ---

        // أ) الخطوط الأفقية (Linear Y-Axis)
        for (i in 0..100 step 10) {
            val ly = getY(i.toDouble())
            c.drawLine(graphRect.left, ly, graphRect.right, ly, if (i % 50 == 0) ReportStyle.graphMajorGridPaint else ReportStyle.graphMinorGridPaint)
            // تسمية المحور Y (النسبة المئوية)
            if (i % 20 == 0) {
                c.drawText(i.toString(), graphRect.left - 5f, ly + 3f, Paint(ReportStyle.axisLabelPaint).apply { textAlign = Paint.Align.RIGHT })
            }
        }
        // عنوان المحور Y (مدور)
        c.save()
        c.rotate(-90f, rect.left + 8f, graphRect.centerY())
        c.drawText("% Passing", rect.left + 8f, graphRect.centerY(), ReportStyle.axisLabelPaint)
        c.restore()

        // ب) الخطوط الرأسية (Logarithmic X-Axis)
        val cycles = listOf(0.01, 0.1, 1.0, 10.0)
        for (base in cycles) {
            for (factor in 1..9) {
                val value = base * factor
                if (value > 100) break // لا نرسم فوق 100

                val lx = getX(value)
                // تأكد أن الخط داخل الصندوق
                if (lx > graphRect.right + 0.5f) continue

                val isMajor = factor == 1
                val paint = if (isMajor) ReportStyle.graphMajorGridPaint else ReportStyle.graphMinorGridPaint
                c.drawLine(lx, graphRect.top, lx, graphRect.bottom, paint)

                // تسمية المحور X (للقيم الرئيسية فقط)
                if (isMajor || (factor == 5 && graphRect.width() > 300)) {
                    val label = fmtVal(value)
                    c.drawText(label, lx, graphRect.bottom + 12f, ReportStyle.axisLabelPaint)
                }
            }
        }
        // إضافة رقم 100 في النهاية
        c.drawText("100", graphRect.right, graphRect.bottom + 12f, ReportStyle.axisLabelPaint)

        // عنوان المحور X
        c.drawText("Grain Size (mm)", graphRect.centerX(), rect.bottom - 5f, ReportStyle.axisLabelPaint)

        // --- 2. رسم حدود المواصفة (Spec Envelope) ---
        spec?.limits?.let { limits ->
            if (limits.isNotEmpty()) {
                val sorted = limits.sortedBy { it.sizeMm }
                val pathMin = Path()
                val pathMax = Path()

                var isFirst = true
                sorted.forEach { l ->
                    val px = getX(l.sizeMm)
                    val pyMin = getY(l.minPassing)
                    val pyMax = getY(l.maxPassing)

                    if (isFirst) {
                        pathMin.moveTo(px, pyMin)
                        pathMax.moveTo(px, pyMax)
                        isFirst = false
                    } else {
                        pathMin.lineTo(px, pyMin)
                        pathMax.lineTo(px, pyMax)
                    }
                }
                c.drawPath(pathMin, ReportStyle.specLimitPaint)
                c.drawPath(pathMax, ReportStyle.specLimitPaint)
            }
        }

        // --- 3. رسم منحنى التدرج (The Curve) ---
        val points = result.sieves
            .filter { !it.isPan && it.retainedWeight.isNotEmpty() && it.sizeMm >= 0.01 }
            .sortedBy { it.sizeMm }

        if (points.isNotEmpty()) {
            val path = Path()
            points.forEachIndexed { i, s ->
                val px = getX(s.sizeMm)
                val py = getY(s.percentPassing)

                if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)

                // نقطة بيضاء بحدود زرقاء لجعلها بارزة
                val dotPaint = Paint().apply { color = ReportStyle.COLOR_PRIMARY; style = Paint.Style.FILL }
                c.drawCircle(px, py, 3f, dotPaint)
            }
            c.drawPath(path, ReportStyle.curvePaint)
        }
    }

    // ========================================================================
    // 5. FOOTER SECTION
    // ========================================================================
    private fun drawFooter(c: Canvas, rect: RectF, profile: OrganizationProfile) {
        val boxWidth = rect.width() / 3f

        drawSignatureBox(c, rect.left, rect.top, boxWidth, rect.height(), "Tested By", profile.footerTestedByTitle)
        drawSignatureBox(c, rect.left + boxWidth, rect.top, boxWidth, rect.height(), "Checked By", profile.footerCheckedByTitle)
        drawSignatureBox(c, rect.left + 2 * boxWidth, rect.top, boxWidth, rect.height(), "Approved By", profile.footerApprovedByTitle)
    }

    private fun drawSignatureBox(c: Canvas, x: Float, y: Float, w: Float, h: Float, label: String, title: String) {
        c.drawRect(x, y, x + w, y + h, ReportStyle.borderPaint)
        c.drawText(label, x + 5f, y + 15f, ReportStyle.headerLabelPaint)

        // خط التوقيع
        val lineY = y + h - 20f
        c.drawLine(x + 15f, lineY, x + w - 15f, lineY, ReportStyle.graphMinorGridPaint)

        c.drawText(title, x + w / 2, y + h - 5f, Paint(ReportStyle.headerLabelPaint).apply { textAlign = Paint.Align.CENTER })
    }

    // Helpers
    private fun fmt(d: Double?): String = d?.let { String.format(Locale.US, "%.1f", it) } ?: "-"
    private fun fmtVal(d: Double): String = if (d >= 1.0) d.toInt().toString() else d.toString()

    private fun drawCenteredText(c: Canvas, text: String, x: Float, y: Float, paint: Paint) {
        paint.textAlign = Paint.Align.CENTER
        c.drawText(text, x, y, paint)
    }
}