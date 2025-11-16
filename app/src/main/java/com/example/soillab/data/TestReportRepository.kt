package com.example.soillab.data

import kotlinx.coroutines.flow.Flow

/**
 * التنفيذ الفعلي لـ IReportRepository باستخدام Room DAO.
 * (محدث ليقوم بتنفيذ الواجهة بشكل صحيح مع 'override')
 */
class TestReportRepository(private val dao: ReportDao) : IReportRepository {

    // --- Projects & Boreholes ---
    override val projects: Flow<List<Project>> = dao.getProjects()
    override suspend fun saveProject(project: Project) = dao.saveProject(project)
    override suspend fun getProjectById(id: String): Project? = dao.getProjectById(id)
    override suspend fun deleteProject(projectId: String) = dao.deleteProject(projectId)

    override val boreholes: Flow<List<Borehole>> = dao.getAllBoreholes()
    // 🟢 (تصحيح) إزالة 'override suspend'
    override fun getBoreholesForProject(projectId: String): Flow<List<Borehole>> = dao.getBoreholesForProject(projectId)
    override suspend fun saveBorehole(borehole: Borehole) = dao.saveBorehole(borehole)
    override suspend fun getBoreholeById(id: String): Borehole? = dao.getBoreholeById(id)
    override suspend fun deleteBorehole(boreholeId: String) = dao.deleteBorehole(boreholeId)


    // --- Atterberg Reports ---
    override val atterbergReports: Flow<List<AtterbergReport>> = dao.getAtterbergReports()
    override fun getAtterbergReportsForBorehole(boreholeId: String): Flow<List<AtterbergReport>> = dao.getAtterbergReportsForBorehole(boreholeId)
    override suspend fun getAtterbergReportById(id: String): AtterbergReport? = dao.getAtterbergReportById(id)
    override suspend fun saveAtterbergReport(report: AtterbergReport) = dao.saveAtterbergReport(report)
    override suspend fun deleteAtterbergReport(reportId: String) = dao.deleteAtterbergReport(reportId)

    // --- CBR Reports ---
    override val cbrReports: Flow<List<CBRReport>> = dao.getCBRReports()
    override fun getCBRReportsForBorehole(boreholeId: String): Flow<List<CBRReport>> = dao.getCBRReportsForBorehole(boreholeId)
    override suspend fun getCBRReportById(id: String): CBRReport? = dao.getCBRReportById(id)
    override suspend fun saveCBRReport(report: CBRReport) = dao.saveCBRReport(report)
    override suspend fun deleteCBRReport(reportId: String) = dao.deleteCBRReport(reportId)

    // --- Sieve Analysis Reports ---
    override val sieveAnalysisReports: Flow<List<SieveAnalysisReport>> = dao.getSieveAnalysisReports()
    override fun getSieveAnalysisReportsForBorehole(boreholeId: String): Flow<List<SieveAnalysisReport>> = dao.getSieveAnalysisReportsForBorehole(boreholeId)
    override suspend fun getSieveAnalysisReportById(id: String): SieveAnalysisReport? = dao.getSieveAnalysisReportById(id)
    override suspend fun saveSieveAnalysisReport(report: SieveAnalysisReport) = dao.saveSieveAnalysisReport(report)
    override suspend fun deleteSieveAnalysisReport(reportId: String) = dao.deleteSieveAnalysisReport(reportId)

    // --- Custom Specifications ---
    override val customSpecifications: Flow<List<Specification>> = dao.getCustomSpecifications()
    override suspend fun saveCustomSpecification(spec: Specification) = dao.saveCustomSpecification(spec)
    override suspend fun deleteCustomSpecification(specId: String) = dao.deleteCustomSpecification(specId)

    // --- Proctor Reports ---
    override val proctorReports: Flow<List<ProctorReport>> = dao.getProctorReports()
    override fun getProctorReportsForBorehole(boreholeId: String): Flow<List<ProctorReport>> = dao.getProctorReportsForBorehole(boreholeId)
    override suspend fun saveProctorReport(report: ProctorReport) = dao.saveProctorReport(report)
    override suspend fun getProctorReportById(id: String): ProctorReport? = dao.getProctorReportById(id)
    override suspend fun deleteProctorReport(id: String) = dao.deleteProctorReport(id)

    // --- Specific Gravity Reports ---
    override val specificGravityReports: Flow<List<SpecificGravityReport>> = dao.getSpecificGravityReports()
    override fun getSpecificGravityReportsForBorehole(boreholeId: String): Flow<List<SpecificGravityReport>> = dao.getSpecificGravityReportsForBorehole(boreholeId)
    override suspend fun saveSpecificGravityReport(report: SpecificGravityReport) = dao.saveSpecificGravityReport(report)
    override suspend fun getSpecificGravityReportById(id: String): SpecificGravityReport? = dao.getSpecificGravityReportById(id)
    override suspend fun deleteSpecificGravityReport(id: String) = dao.deleteSpecificGravityReport(id)

    // --- Sand Cone Reports ---
    override val sandConeReports: Flow<List<SandConeReport>> = dao.getSandConeReports()
    override fun getSandConeReportsForBorehole(boreholeId: String): Flow<List<SandConeReport>> = dao.getSandConeReportsForBorehole(boreholeId)
    override suspend fun saveSandConeReport(report: SandConeReport) = dao.saveSandConeReport(report)
    override suspend fun getSandConeReportById(id: String): SandConeReport? = dao.getSandConeReportById(id)
    override suspend fun deleteSandConeReport(id: String) = dao.deleteSandConeReport(id)

    // --- LA Abrasion Reports ---
    override val laAbrasionReports: Flow<List<LAAbrasionReport>> = dao.getLaAbrasionReports()
    override fun getLaAbrasionReportsForBorehole(boreholeId: String): Flow<List<LAAbrasionReport>> = dao.getLaAbrasionReportsForBorehole(boreholeId)
    override suspend fun saveLAAbrasionReport(report: LAAbrasionReport) = dao.saveLAAbrasionReport(report)
    override suspend fun getLAAbrasionReportById(id: String): LAAbrasionReport? = dao.getLAAbrasionReportById(id)
    override suspend fun deleteLAAbrasionReport(id: String) = dao.deleteLAAbrasionReport(id)

    // --- Particle Shape Reports ---
    override val particleShapeReports: Flow<List<ParticleShapeReport>> = dao.getParticleShapeReports()
    override fun getParticleShapeReportsForBorehole(boreholeId: String): Flow<List<ParticleShapeReport>> = dao.getParticleShapeReportsForBorehole(boreholeId)
    override suspend fun saveParticleShapeReport(report: ParticleShapeReport) = dao.saveParticleShapeReport(report)
    override suspend fun getParticleShapeReportById(id: String): ParticleShapeReport? = dao.getParticleShapeReportById(id)
    override suspend fun deleteParticleShapeReport(id: String) = dao.deleteParticleShapeReport(id)

    // --- Soundness Reports ---
    override val soundnessReports: Flow<List<SoundnessReport>> = dao.getSoundnessReports()
    override fun getSoundnessReportsForBorehole(boreholeId: String): Flow<List<SoundnessReport>> = dao.getSoundnessReportsForBorehole(boreholeId)
    override suspend fun saveSoundnessReport(report: SoundnessReport) = dao.saveSoundnessReport(report)
    override suspend fun getSoundnessReportById(id: String): SoundnessReport? = dao.getSoundnessReportById(id)
    override suspend fun deleteSoundnessReport(id: String) = dao.deleteSoundnessReport(id)

    // --- Clay Lumps Reports ---
    override val clayLumpsReports: Flow<List<ClayLumpsReport>> = dao.getClayLumpsReports()
    override fun getClayLumpsReportsForBorehole(boreholeId: String): Flow<List<ClayLumpsReport>> = dao.getClayLumpsReportsForBorehole(boreholeId)
    override suspend fun saveClayLumpsReport(report: ClayLumpsReport) = dao.saveClayLumpsReport(report)
    override suspend fun getClayLumpsReportById(id: String): ClayLumpsReport? = dao.getClayLumpsReportById(id)
    override suspend fun deleteClayLumpsReport(id: String) = dao.deleteClayLumpsReport(id)

    // --- Sand Equivalent Reports ---
    override val sandEquivalentReports: Flow<List<SandEquivalentReport>> = dao.getSandEquivalentReports()
    override fun getSandEquivalentReportsForBorehole(boreholeId: String): Flow<List<SandEquivalentReport>> = dao.getSandEquivalentReportsForBorehole(boreholeId)
    override suspend fun saveSandEquivalentReport(report: SandEquivalentReport) = dao.saveSandEquivalentReport(report)
    override suspend fun getSandEquivalentReportById(id: String): SandEquivalentReport? = dao.getSandEquivalentReportById(id)
    override suspend fun deleteSandEquivalentReport(id: String) = dao.deleteSandEquivalentReport(id)

    // --- Resilient Modulus Reports ---
    override val resilientModulusReports: Flow<List<ResilientModulusReport>> = dao.getResilientModulusReports()
    override fun getResilientModulusReportsForBorehole(boreholeId: String): Flow<List<ResilientModulusReport>> = dao.getResilientModulusReportsForBorehole(boreholeId)
    override suspend fun saveResilientModulusReport(report: ResilientModulusReport) = dao.saveResilientModulusReport(report)
    override suspend fun getResilientModulusReportById(id: String): ResilientModulusReport? = dao.getResilientModulusReportById(id)
    override suspend fun deleteResilientModulusReport(id: String) = dao.deleteResilientModulusReport(id)

    // --- (إضافة جديدة) Oversize Correction Reports (ASTM D4718) ---
    override val oversizeCorrectionReports: Flow<List<OversizeCorrectionReport>> = dao.getOversizeCorrectionReports()
    override fun getOversizeCorrectionReportsForBorehole(boreholeId: String): Flow<List<OversizeCorrectionReport>> = dao.getOversizeCorrectionReportsForBorehole(boreholeId)
    override suspend fun saveOversizeCorrectionReport(report: OversizeCorrectionReport) = dao.saveOversizeCorrectionReport(report)
    override suspend fun getOversizeCorrectionReportById(id: String): OversizeCorrectionReport? = dao.getOversizeCorrectionReportById(id)
    override suspend fun deleteOversizeCorrectionReport(id: String) = dao.deleteOversizeCorrectionReport(id)
}