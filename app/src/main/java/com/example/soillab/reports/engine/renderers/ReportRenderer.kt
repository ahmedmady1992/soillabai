package com.example.soillab.reports.engine.renderers

import android.graphics.Canvas
import android.graphics.RectF
import com.example.soillab.reports.engine.ReportStyle

/**
 * واجهة عامة لأي "راسم" محتوى تقرير.
 * أي اختبار جديد يجب أن ينفذ هذه الواجهة.
 */
interface ReportRenderer {
    /**
     * @param canvas القماش الذي سنرسم عليه
     * @param contentRect المساحة المتاحة للرسم (داخل الإطار)
     * @param style كائن يحتوي على الأقلام والخطوط الموحدة (للحفاظ على نفس الستايل)
     */
    fun draw(canvas: Canvas, contentRect: RectF, style: ReportStyle)
}