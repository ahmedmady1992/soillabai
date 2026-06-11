package com.example.soillab.analysis

import com.example.soillab.data.ReportSummary
import com.example.soillab.project.Borehole
import com.example.soillab.ui.navigation.AppScreen
import javax.inject.Inject
import javax.inject.Singleton

/**
 * محرك تحليل هندسي ذكي (AI Auditor)
 * يقوم بتجهيز "سياق هندسي" شامل للذكاء الاصطناعي عن الجسة وتاريخها.
 */
@Singleton
class AiEngineeringAuditor @Inject constructor() {

    /**
     * يقوم بتحويل بيانات الجسة وكافة اختباراتها إلى نص تقني يفهمه الذكاء الاصطناعي.
     */
    fun generateBoreholeContext(
        borehole: Borehole,
        reports: List<ReportSummary>
    ): String {
        val sb = StringBuilder()
        sb.append("سياق هندسي للجسة: ${borehole.boreholeName}\n")
        sb.append("- العمق الكلي: ${borehole.depth ?: "غير محدد"} متر\n")
        sb.append("- الموقع (Lat/Lon): ${borehole.latitude}, ${borehole.longitude}\n")
        sb.append("- تاريخ التأسيس: ${borehole.dateCreated}\n\n")

        if (reports.isEmpty()) {
            sb.append("لا توجد اختبارات معملية مسجلة لهذه الجسة حتى الآن.\n")
        } else {
            sb.append("سجل الاختبارات المعملية (${reports.size} اختبار):\n")
            reports.forEachIndexed { index, report ->
                val testName = try {
                    AppScreen.valueOf(report.testType).title
                } catch (e: Exception) {
                    report.testType
                }
                sb.append("${index + 1}. $testName (عينة: ${report.sampleNo}): ${report.summaryText} [بتاريخ ${report.testDate}]\n")
            }
        }
        
        sb.append("\nالتحليل الهندسي المطلوب:\n")
        sb.append("1. مراجعة التوافق بين الاختبارات (مثلاً: هل قيم CBR تتوافق مع تصنيف التربة؟).\n")
        sb.append("2. تحديد أي فجوات في البيانات أو نتائج غير منطقية.\n")
        sb.append("3. تقديم توصيات عامة بناءً على هذا الملف التعريفي للتربة.")

        return sb.toString()
    }
}
