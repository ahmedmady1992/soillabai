package com.example.soillab.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.soillab.project.Borehole // Corrected import for Borehole

/**
 * ReportSummary Entity
 * هذا الجدول يعمل كفهرس سريع (Index/Lookup Table) لجميع التقارير في النظام.
 * * الفائدة: بدلاً من الاستعلام عن 15 جدول مختلف لعرض قائمة "أحدث الاختبارات"،
 * نستعلم عن هذا الجدول فقط. يجب تحديثه عند حفظ أي تقرير.
 */
@Entity(
    tableName = "report_summaries",
    indices = [
        Index(value = ["boreholeId"]),
        Index(value = ["testType"])
    ],
    foreignKeys = [
        ForeignKey(
            entity = Borehole::class,
            parentColumns = ["boreholeId"], // Corrected parent column
            childColumns = ["boreholeId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class ReportSummary(
    @PrimaryKey
    val reportId: String, // نفس الـ UUID للتقرير الأصلي في جدوله الخاص

    val boreholeId: String?, // Made nullable to support unlinked reports

    val testType: String, // نخزن اسم الـ Enum كنص (مثلاً "SIEVE_ANALYSIS")

    val sampleNo: String,

    val testDate: String,

    val summaryText: String, // ملخص سريع للنتيجة (مثلاً: "A-1-a (0) | GW")

    val isSynced: Boolean = false,

    val lastUpdated: Long = System.currentTimeMillis()
)
