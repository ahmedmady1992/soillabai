package com.example.soillab.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.soillab.project.Borehole
import kotlinx.serialization.Serializable

/**
 * ReportSummary Entity (Refactored)
 * فهرس سريع لجميع الاختبارات.
 * يتم تحديث هذا الجدول تلقائياً عبر الـ Repository عند حفظ أي اختبار.
 */
@Serializable
@Entity(
    tableName = "report_summaries",
    indices = [
        Index(value = ["boreholeId"]),
        Index(value = ["testType"]),
        Index(value = ["testDateLong"]),
        Index(value = ["userId"]),
        Index(value = ["sampleNo"])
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

    val userId: String = "", // Added for Multi-user

    val boreholeId: String?,

    val testType: String, // e.g., "ATTERBERG", "PROCTOR"

    val sampleNo: String,

    val testDate: String, // للعرض (String)
    
    val testDateLong: Long, // للفرز (Long)

    val summaryText: String, // e.g., "LL: 45, PI: 20"

    val status: String = "COMPLETED", // DRAFT, COMPLETED, SYNCED

    val lastUpdated: Long = System.currentTimeMillis(),

    val isSynced: Boolean = false, // Added for Cloud Sync
    val updatedAt: Long = System.currentTimeMillis(), // Added for Cloud Sync
    val hasLocalDetails: Boolean = true, // True if full test data exists in local Room
    val deletedAt: Long? = null // For Soft Delete
)
