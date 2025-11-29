package com.example.soillab.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.soillab.project.Borehole

/**
 * ReportSummary Entity (Refactored)
 * فهرس سريع لجميع الاختبارات.
 * يتم تحديث هذا الجدول تلقائياً عبر الـ Repository عند حفظ أي اختبار.
 */
@Entity(
    tableName = "report_summaries",
    indices = [
        Index(value = ["boreholeId"]),
        Index(value = ["testType"]),
        Index(value = ["testDateLong"]) // فهرس للترتيب الزمني السريع
    ],
    foreignKeys = [
        ForeignKey(
            entity = Borehole::class,
            parentColumns = ["boreholeId"],
            childColumns = ["boreholeId"],
            onDelete = ForeignKey.SET_NULL
        )
    ]
)
data class ReportSummary(
    @PrimaryKey
    val reportId: String, // يرتبط بـ testId في جدول الاختبار (مثل atterberg_tests)

    val boreholeId: String?,

    val testType: String, // e.g., "ATTERBERG", "PROCTOR"

    val sampleNo: String,

    val testDate: String, // للعرض (String)
    
    val testDateLong: Long, // للفرز (Long)

    val summaryText: String, // e.g., "LL: 45, PI: 20"

    val status: String = "COMPLETED", // DRAFT, COMPLETED, SYNCED

    val lastUpdated: Long = System.currentTimeMillis()
)
