package com.example.soillab.data

import kotlinx.coroutines.flow.Flow

/**
 * واجهة لتعريف العمليات المتاحة على مستودع التقارير
 * (محدثة لتشمل دوال جلب البيانات للجسّات والمشاريع)
 */
interface IReportRepository {

    // --- Projects & Boreholes ---
    val projects: Flow<List<Project>>
    suspend fun saveProject(project: Project)
    suspend fun getProjectById(id: String): Project?
    suspend fun deleteProject(projectId: String)

    val boreholes: Flow<List<Borehole>> // (ملاحظة: هذا قد يجلب جميع الجسّات، ربما نحتاج دالة مخصصة)
    // 🟢 (تصحيح) إزالة 'suspend'. هذه الدالة تُرجع Flow ولا تحتاج أن تكون معلقة
    fun getBoreholesForProject(projectId: String): Flow<List<Borehole>>
    suspend fun saveBorehole(borehole: Borehole)
    suspend fun getBoreholeById(id: String): Borehole?
    suspend fun deleteBorehole(boreholeId: String)


    // --- Atterberg Reports ---
    val atterbergReports: Flow<List<AtterbergReport>> // (لـ ReportsHub)
    fun getAtterbergReportsForBorehole(boreholeId: String): Flow<List<AtterbergReport>> // (جديد)
    suspend fun getAtterbergReportById(id: String): AtterbergReport?
    suspend fun saveAtterbergReport(report: AtterbergReport)
    suspend fun deleteAtterbergReport(reportId: String)

    // --- CBR Reports ---
    val cbrReports: Flow<List<CBRReport>>
    fun getCBRReportsForBorehole(boreholeId: String): Flow<List<CBRReport>> // (جديد)
    suspend fun getCBRReportById(id: String): CBRReport?
    suspend fun saveCBRReport(report: CBRReport)
    suspend fun deleteCBRReport(reportId: String)

    // --- Sieve Analysis Reports ---
    val sieveAnalysisReports: Flow<List<SieveAnalysisReport>>
    fun getSieveAnalysisReportsForBorehole(boreholeId: String): Flow<List<SieveAnalysisReport>> // (جديد)
    suspend fun getSieveAnalysisReportById(id: String): SieveAnalysisReport?
    suspend fun saveSieveAnalysisReport(report: SieveAnalysisReport)
    suspend fun deleteSieveAnalysisReport(reportId: String)

    // --- Custom Specifications ---
    val customSpecifications: Flow<List<Specification>>
    suspend fun saveCustomSpecification(spec: Specification)
    suspend fun deleteCustomSpecification(specId: String)

    // --- Proctor Reports ---
    val proctorReports: Flow<List<ProctorReport>>
    fun getProctorReportsForBorehole(boreholeId: String): Flow<List<ProctorReport>> // (جديد)
    suspend fun saveProctorReport(report: ProctorReport)
    suspend fun getProctorReportById(id: String): ProctorReport?
    suspend fun deleteProctorReport(id: String)

    // --- Specific Gravity Reports ---
    val specificGravityReports: Flow<List<SpecificGravityReport>>
    fun getSpecificGravityReportsForBorehole(boreholeId: String): Flow<List<SpecificGravityReport>> // (جديد)
    suspend fun saveSpecificGravityReport(report: SpecificGravityReport)
    suspend fun getSpecificGravityReportById(id: String): SpecificGravityReport?
    suspend fun deleteSpecificGravityReport(id: String)

    // --- Sand Cone Reports ---
    val sandConeReports: Flow<List<SandConeReport>>
    fun getSandConeReportsForBorehole(boreholeId: String): Flow<List<SandConeReport>> // (جديد)
    suspend fun saveSandConeReport(report: SandConeReport)
    suspend fun getSandConeReportById(id: String): SandConeReport?
    suspend fun deleteSandConeReport(id: String)

    // --- LA Abrasion Reports ---
    val laAbrasionReports: Flow<List<LAAbrasionReport>>
    fun getLaAbrasionReportsForBorehole(boreholeId: String): Flow<List<LAAbrasionReport>> // (جديد)
    suspend fun saveLAAbrasionReport(report: LAAbrasionReport)
    suspend fun getLAAbrasionReportById(id: String): LAAbrasionReport?
    suspend fun deleteLAAbrasionReport(id: String)

    // --- Particle Shape Reports ---
    val particleShapeReports: Flow<List<ParticleShapeReport>>
    fun getParticleShapeReportsForBorehole(boreholeId: String): Flow<List<ParticleShapeReport>> // (جديد)
    suspend fun saveParticleShapeReport(report: ParticleShapeReport)
    suspend fun getParticleShapeReportById(id: String): ParticleShapeReport?
    suspend fun deleteParticleShapeReport(id: String)

    // --- Soundness Reports ---
    val soundnessReports: Flow<List<SoundnessReport>>
    fun getSoundnessReportsForBorehole(boreholeId: String): Flow<List<SoundnessReport>> // (جديد)
    suspend fun saveSoundnessReport(report: SoundnessReport)
    suspend fun getSoundnessReportById(id: String): SoundnessReport?
    suspend fun deleteSoundnessReport(id: String)

    // --- Clay Lumps Reports ---
    val clayLumpsReports: Flow<List<ClayLumpsReport>>
    fun getClayLumpsReportsForBorehole(boreholeId: String): Flow<List<ClayLumpsReport>> // (جديد)
    suspend fun saveClayLumpsReport(report: ClayLumpsReport)
    suspend fun getClayLumpsReportById(id: String): ClayLumpsReport?
    suspend fun deleteClayLumpsReport(id: String)

    // --- Sand Equivalent Reports ---
    val sandEquivalentReports: Flow<List<SandEquivalentReport>>
    fun getSandEquivalentReportsForBorehole(boreholeId: String): Flow<List<SandEquivalentReport>> // (جديد)
    suspend fun saveSandEquivalentReport(report: SandEquivalentReport)
    suspend fun getSandEquivalentReportById(id: String): SandEquivalentReport?
    suspend fun deleteSandEquivalentReport(id: String)

    // --- Resilient Modulus Reports ---
    val resilientModulusReports: Flow<List<ResilientModulusReport>>
    fun getResilientModulusReportsForBorehole(boreholeId: String): Flow<List<ResilientModulusReport>> // (جديد)
    suspend fun saveResilientModulusReport(report: ResilientModulusReport)
    suspend fun getResilientModulusReportById(id: String): ResilientModulusReport?
    suspend fun deleteResilientModulusReport(id: String)

    // --- (إضافة جديدة) Oversize Correction Reports (ASTM D4718) ---
    val oversizeCorrectionReports: Flow<List<OversizeCorrectionReport>>
    fun getOversizeCorrectionReportsForBorehole(boreholeId: String): Flow<List<OversizeCorrectionReport>>
    suspend fun saveOversizeCorrectionReport(report: OversizeCorrectionReport)
    suspend fun getOversizeCorrectionReportById(id: String): OversizeCorrectionReport?
    suspend fun deleteOversizeCorrectionReport(id: String)

    // --- (إضافة جديدة) Direct Shear Reports (ASTM D3080) ---
    val directShearReports: Flow<List<DirectShearReport>>
    fun getDirectShearReportsForBorehole(boreholeId: String): Flow<List<DirectShearReport>>
    suspend fun saveDirectShearReport(report: DirectShearReport)
    suspend fun getDirectShearReportById(id: String): DirectShearReport?
    suspend fun deleteDirectShearReport(id: String)

    // --- (إضافة جديدة) Unconfined Compression Reports (ASTM D2166) ---
    val unconfinedTestReports: Flow<List<UnconfinedTestReport>>
    fun getUnconfinedTestReportsForBorehole(boreholeId: String): Flow<List<UnconfinedTestReport>>
    suspend fun saveUnconfinedTestReport(report: UnconfinedTestReport)
    suspend fun getUnconfinedTestReportById(id: String): UnconfinedTestReport?
    suspend fun deleteUnconfinedTestReport(id: String)

    // --- (إضافة جديدة) UU Triaxial Reports (ASTM D2850) ---
    val triaxialTestReports: Flow<List<TriaxialTestReport>>
    fun getTriaxialTestReportsForBorehole(boreholeId: String): Flow<List<TriaxialTestReport>>
    suspend fun saveTriaxialTestReport(report: TriaxialTestReport)
    suspend fun getTriaxialTestReportById(id: String): TriaxialTestReport?
    suspend fun deleteTriaxialTestReport(id: String)

    // --- (إضافة جديدة) Consolidation Reports (ASTM D2435) ---
    val consolidationTestReports: Flow<List<ConsolidationTestReport>>
    fun getConsolidationTestReportsForBorehole(boreholeId: String): Flow<List<ConsolidationTestReport>>
    suspend fun saveConsolidationTestReport(report: ConsolidationTestReport)
    suspend fun getConsolidationTestReportById(id: String): ConsolidationTestReport?
    suspend fun deleteConsolidationTestReport(id: String)
}