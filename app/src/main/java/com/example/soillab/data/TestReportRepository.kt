package com.example.soillab.data

import kotlinx.coroutines.flow.Flow

/**
 * واجهة لتعريف العمليات المتاحة على مستودع التقارير
 */
interface IReportRepository {
    // Atterberg
    val atterbergReports: Flow<List<AtterbergReport>>
    suspend fun getAtterbergReportById(id: String): AtterbergReport?
    suspend fun saveAtterbergReport(report: AtterbergReport)
    suspend fun deleteAtterbergReport(reportId: String)
    // CBR
    val cbrReports: Flow<List<CBRReport>>
    suspend fun getCBRReportById(id: String): CBRReport?
    suspend fun saveCBRReport(report: CBRReport)
    suspend fun deleteCBRReport(reportId: String)
    // Sieve
    val sieveAnalysisReports: Flow<List<SieveAnalysisReport>>
    suspend fun getSieveAnalysisReportById(id: String): SieveAnalysisReport?
    suspend fun saveSieveAnalysisReport(report: SieveAnalysisReport)
    suspend fun deleteSieveAnalysisReport(reportId: String)
    // Specs
    val customSpecifications: Flow<List<Specification>>
    suspend fun saveCustomSpecification(spec: Specification)
    suspend fun deleteCustomSpecification(specId: String)
    // Proctor
    val proctorReports: Flow<List<ProctorReport>>
    suspend fun saveProctorReport(report: ProctorReport)
    suspend fun getProctorReportById(id: String): ProctorReport?
    suspend fun deleteProctorReport(id: String)
    // GS
    val specificGravityReports: Flow<List<SpecificGravityReport>>
    suspend fun saveSpecificGravityReport(report: SpecificGravityReport)
    suspend fun getSpecificGravityReportById(id: String): SpecificGravityReport?
    suspend fun deleteSpecificGravityReport(id: String)
    // Sand Cone
    val sandConeReports: Flow<List<SandConeReport>>
    suspend fun saveSandConeReport(report: SandConeReport)
    suspend fun getSandConeReportById(id: String): SandConeReport?
    suspend fun deleteSandConeReport(id: String)
    // LA Abrasion
    val laAbrasionReports: Flow<List<LAAbrasionReport>>
    suspend fun saveLAAbrasionReport(report: LAAbrasionReport)
    suspend fun getLAAbrasionReportById(id: String): LAAbrasionReport?
    suspend fun deleteLAAbrasionReport(id: String)
    // Particle Shape
    val particleShapeReports: Flow<List<ParticleShapeReport>>
    suspend fun saveParticleShapeReport(report: ParticleShapeReport)
    suspend fun getParticleShapeReportById(id: String): ParticleShapeReport?
    suspend fun deleteParticleShapeReport(id: String)
    // Soundness
    val soundnessReports: Flow<List<SoundnessReport>>
    suspend fun saveSoundnessReport(report: SoundnessReport)
    suspend fun getSoundnessReportById(id: String): SoundnessReport?
    suspend fun deleteSoundnessReport(id: String)
    // Clay Lumps
    val clayLumpsReports: Flow<List<ClayLumpsReport>>
    suspend fun saveClayLumpsReport(report: ClayLumpsReport)
    suspend fun getClayLumpsReportById(id: String): ClayLumpsReport?
    suspend fun deleteClayLumpsReport(id: String)
    // Sand Equivalent
    val sandEquivalentReports: Flow<List<SandEquivalentReport>>
    suspend fun saveSandEquivalentReport(report: SandEquivalentReport)
    suspend fun getSandEquivalentReportById(id: String): SandEquivalentReport?
    suspend fun deleteSandEquivalentReport(id: String)
}

/**
 * التنفيذ الفعلي لـ IReportRepository باستخدام Room DAO.
 *
 * تم تغيير المُنشئ (Constructor) إلى (private val dao: ReportDao).
 */
class TestReportRepository(private val dao: ReportDao) : IReportRepository {

    // --- تطبيق وظائف Atterberg (باستخدام DAO) ---
    override val atterbergReports: Flow<List<AtterbergReport>> = dao.getAtterbergReports()
    override suspend fun getAtterbergReportById(id: String): AtterbergReport? = dao.getAtterbergReportById(id)
    override suspend fun saveAtterbergReport(report: AtterbergReport) = dao.saveAtterbergReport(report)
    override suspend fun deleteAtterbergReport(reportId: String) = dao.deleteAtterbergReport(reportId)

    // --- تطبيق وظائف CBR (باستخدام DAO) ---
    override val cbrReports: Flow<List<CBRReport>> = dao.getCBRReports()
    override suspend fun getCBRReportById(id: String): CBRReport? = dao.getCBRReportById(id)
    override suspend fun saveCBRReport(report: CBRReport) = dao.saveCBRReport(report)
    override suspend fun deleteCBRReport(reportId: String) = dao.deleteCBRReport(reportId)

    // --- تطبيق وظائف التحليل المنخلي (باستخدام DAO) ---
    override val sieveAnalysisReports: Flow<List<SieveAnalysisReport>> = dao.getSieveAnalysisReports()
    override suspend fun getSieveAnalysisReportById(id: String): SieveAnalysisReport? = dao.getSieveAnalysisReportById(id)
    override suspend fun saveSieveAnalysisReport(report: SieveAnalysisReport) = dao.saveSieveAnalysisReport(report)
    override suspend fun deleteSieveAnalysisReport(reportId: String) = dao.deleteSieveAnalysisReport(reportId)

    // --- تطبيق وظائف المواصفات المخصصة (باستخدام DAO) ---
    override val customSpecifications: Flow<List<Specification>> = dao.getCustomSpecifications()
    override suspend fun saveCustomSpecification(spec: Specification) = dao.saveCustomSpecification(spec)
    override suspend fun deleteCustomSpecification(specId: String) = dao.deleteCustomSpecification(specId)

    // --- تطبيق وظائف بروكتور (باستخدام DAO) ---
    override val proctorReports: Flow<List<ProctorReport>> = dao.getProctorReports()
    override suspend fun saveProctorReport(report: ProctorReport) = dao.saveProctorReport(report)
    override suspend fun getProctorReportById(id: String): ProctorReport? = dao.getProctorReportById(id)
    override suspend fun deleteProctorReport(id: String) = dao.deleteProctorReport(id)

    // --- تطبيق وظائف الوزن النوعي (باستخدام DAO) ---
    override val specificGravityReports: Flow<List<SpecificGravityReport>> = dao.getSpecificGravityReports()
    override suspend fun saveSpecificGravityReport(report: SpecificGravityReport) = dao.saveSpecificGravityReport(report)
    override suspend fun getSpecificGravityReportById(id: String): SpecificGravityReport? = dao.getSpecificGravityReportById(id)
    override suspend fun deleteSpecificGravityReport(id: String) = dao.deleteSpecificGravityReport(id)

    // --- تطبيق وظائف المخروط الرملي (باستخدام DAO) ---
    override val sandConeReports: Flow<List<SandConeReport>> = dao.getSandConeReports()
    override suspend fun saveSandConeReport(report: SandConeReport) = dao.saveSandConeReport(report)
    override suspend fun getSandConeReportById(id: String): SandConeReport? = dao.getSandConeReportById(id)
    override suspend fun deleteSandConeReport(id: String) = dao.deleteSandConeReport(id)

    // --- تطبيق وظائف لوس أنجلوس (باستخدام DAO) ---
    // 🟢 التصحيح: تغيير الاسم ليتطابق مع DAO
    override val laAbrasionReports: Flow<List<LAAbrasionReport>> = dao.getLaAbrasionReports()
    override suspend fun saveLAAbrasionReport(report: LAAbrasionReport) = dao.saveLAAbrasionReport(report)
    override suspend fun getLAAbrasionReportById(id: String): LAAbrasionReport? = dao.getLAAbrasionReportById(id)
    override suspend fun deleteLAAbrasionReport(id: String) = dao.deleteLAAbrasionReport(id)

    // --- تطبيق وظائف شكل الحبيبات (باستخدام DAO) ---
    override val particleShapeReports: Flow<List<ParticleShapeReport>> = dao.getParticleShapeReports()
    override suspend fun saveParticleShapeReport(report: ParticleShapeReport) = dao.saveParticleShapeReport(report)
    override suspend fun getParticleShapeReportById(id: String): ParticleShapeReport? = dao.getParticleShapeReportById(id)
    override suspend fun deleteParticleShapeReport(id: String) = dao.deleteParticleShapeReport(id)

    // --- تطبيق وظائف الأصالة (Soundness) (باستخدام DAO) ---
    override val soundnessReports: Flow<List<SoundnessReport>> = dao.getSoundnessReports()
    override suspend fun saveSoundnessReport(report: SoundnessReport) = dao.saveSoundnessReport(report)
    override suspend fun getSoundnessReportById(id: String): SoundnessReport? = dao.getSoundnessReportById(id)
    override suspend fun deleteSoundnessReport(id: String) = dao.deleteSoundnessReport(id)

    // --- تطبيق وظائف الكتل الطينية (Clay Lumps) (باستخدام DAO) ---
    override val clayLumpsReports: Flow<List<ClayLumpsReport>> = dao.getClayLumpsReports()
    override suspend fun saveClayLumpsReport(report: ClayLumpsReport) = dao.saveClayLumpsReport(report)
    override suspend fun getClayLumpsReportById(id: String): ClayLumpsReport? = dao.getClayLumpsReportById(id)
    override suspend fun deleteClayLumpsReport(id: String) = dao.deleteClayLumpsReport(id)

    // --- تطبيق وظائف المكافئ الرملي (Sand Equivalent) (باستخدام DAO) ---
    override val sandEquivalentReports: Flow<List<SandEquivalentReport>> = dao.getSandEquivalentReports()
    override suspend fun saveSandEquivalentReport(report: SandEquivalentReport) = dao.saveSandEquivalentReport(report)
    override suspend fun getSandEquivalentReportById(id: String): SandEquivalentReport? = dao.getSandEquivalentReportById(id)
    override suspend fun deleteSandEquivalentReport(id: String) = dao.deleteSandEquivalentReport(id)
}
