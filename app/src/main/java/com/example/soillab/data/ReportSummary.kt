package com.example.soillab.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.soillab.ui.navigation.AppScreen

/**
 * ReportSummary Entity
 * هذا الجدول يعمل كفهرس سريع لجميع التقارير الموجودة في النظام.
 * بدلاً من الاستعلام عن 20 جدولاً، نستعلم عن هذا الجدول فقط لعرض القوائم.
 */
@Entity(
    tableName = "report_summaries",
    indices = [Index(value = ["boreholeId"]), Index(value = ["testType"])],
    foreignKeys = [
        ForeignKey(
            entity = Borehole::class,
            parentColumns = ["id"],
            childColumns = ["boreholeId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class ReportSummary(
    @PrimaryKey val reportId: String, // معرف التقرير الأصلي (UUID)
    val boreholeId: String,
    val testType: AppScreen, // نوع الاختبار لتوجيه المستخدم للشاشة الصحيحة
    val sampleNo: String,
    val testDate: String,
    val summaryText: String // ملخص النتيجة، مثلاً: "CBR @ 2.54mm: 15%"
)