package com.example.soillab.data

import androidx.room.*
import com.example.soillab.project.Borehole
import kotlinx.serialization.Serializable
import java.util.UUID

/**
 * يمثل هذا الكيان تقريراً واحداً تم إنشاؤه في النظام.
 * إنه سجل غير قابل للتغيير (Immutable record) للحالة النهائية لاختبار معين.
 */
@Entity(
    tableName = "reports",
    foreignKeys = [
        ForeignKey(
            entity = Borehole::class,
            parentColumns = ["boreholeId"],
            childColumns = ["boreholeId"],
            onDelete = ForeignKey.SET_NULL // عند حذف الجسة، لا نحذف التقارير التاريخية، فقط نفصلها
        )
    ],
    indices = [Index(value = ["boreholeId"]), Index(value = ["originalTestId"])]
)
@Serializable
data class ReportEntity(
    @PrimaryKey
    val reportId: String = UUID.randomUUID().toString(),

    val userId: String = "", // Added for Multi-user
    val boreholeId: String?,

    // معرّف الاختبار الأصلي الذي تم إنشاء التقرير منه (للتتبع)
    val originalTestId: String,

    // نوع الاختبار لتصنيف التقارير
    val testType: String, // e.g., "ATTERBERG", "PROCTOR"

    // رقم إصدار هذا التقرير بالنسبة لنفس الاختبار الأصلي
    val version: Int = 1,

    // تاريخ ووقت إنشاء هذا التقرير
    val createdAt: Long = System.currentTimeMillis(),
    
    // البيانات الوصفية للتقرير للعرض السريع في القوائم
    @Embedded(prefix = "summary_")
    val summary: ReportMetadata,

    // المحتوى الكامل للتقرير كـ JSON Snapshot
    // هذا الحقل يحتوي على كل شيء مطلوب لعرض/طباعة التقرير
    val reportDataJson: String
)

/**
 * يحتوي على البيانات الأساسية لعرضها في قائمة التقارير دون الحاجة
 * لتحليل كامل ملف الـ JSON.
 */
@Serializable
data class ReportMetadata(
    val title: String, // e.g., "Atterberg Limits Test"
    val boreholeName: String, // e.g., "BH-01"
    val sampleId: String, // e.g., "S-02 @ 1.5m"
    val testDate: String
)
