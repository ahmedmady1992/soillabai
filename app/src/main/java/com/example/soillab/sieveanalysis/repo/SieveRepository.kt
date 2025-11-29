package com.example.soillab.sieveanalysis.repo

import com.example.soillab.data.ReportDao
import com.example.soillab.sieveanalysis.SieveAnalysisReport
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/**
 * SieveRepository: واجهة التعامل مع بيانات اختبار التدرج الحبيبي.
 * تم تحديثها لتدعم التعامل مع كائن التقرير الكامل (SieveAnalysisReport)
 * وتوفير دوال الحفظ والاسترجاع المتوافقة مع قاعدة البيانات (Room).
 */
interface SieveRepository {
    // جلب جميع التقارير المرتبطة بجسة (Borehole) معينة (مراقبة حية Flow)
    fun getReportsForBorehole(boreholeId: String): Flow<List<SieveAnalysisReport>>

    // جلب تقرير محدد بواسطة المعرف (للتحرير أو العرض)
    suspend fun getReportById(id: String): SieveAnalysisReport?

    // حفظ تقرير جديد أو تحديث تقرير موجود
    suspend fun saveReport(report: SieveAnalysisReport)

    // حذف تقرير نهائياً
    suspend fun deleteReport(reportId: String)
}

/**
 * Implementation الفعلي للمستودع باستخدام Room Database.
 * يتم حقن ReportDao للوصول المباشر للداتا.
 */
class SieveRepositoryImpl @Inject constructor(
    private val reportDao: ReportDao
) : SieveRepository {

    override fun getReportsForBorehole(boreholeId: String): Flow<List<SieveAnalysisReport>> {
        return reportDao.getSieveAnalysisReportsForBorehole(boreholeId)
    }

    override suspend fun getReportById(id: String): SieveAnalysisReport? {
        return reportDao.getSieveAnalysisReportById(id)
    }

    override suspend fun saveReport(report: SieveAnalysisReport) {
        // الدالة insertSieveAnalysisReport في الـ DAO يجب أن تكون معرفة كـ @Insert(onConflict = OnConflictStrategy.REPLACE)
        reportDao.insertSieveAnalysisReport(report)
    }

    override suspend fun deleteReport(reportId: String) {
        // للحذف، نحتاج أولاً لجلب الكائن (إذا كان الـ DAO يتطلب كائناً للحذف)
        val report = reportDao.getSieveAnalysisReportById(reportId)
        if (report != null) {
            reportDao.deleteSieveAnalysisReport(report)
        }
    }
}