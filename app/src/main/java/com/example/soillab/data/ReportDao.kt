package com.example.soillab.data

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/**
 * واجهة الوصول للبيانات (DAO) لجميع عمليات قاعدة البيانات.
 * (محدثة لتشمل المشاريع والجسّات والفلترة حسب الجسّة)
 */
@Dao
interface ReportDao {

    // --- Projects & Boreholes ---
    @Query("SELECT * FROM projects ORDER BY name ASC")
    fun getProjects(): Flow<List<Project>>
    @Query("SELECT * FROM projects WHERE id = :id")
    suspend fun getProjectById(id: String): Project?
    @Upsert
    suspend fun saveProject(project: Project)
    @Query("DELETE FROM projects WHERE id = :projectId")
    suspend fun deleteProject(projectId: String)

    @Query("SELECT * FROM boreholes WHERE projectId = :projectId ORDER BY name ASC")
    fun getBoreholesForProject(projectId: String): Flow<List<Borehole>>
    @Query("SELECT * FROM boreholes")
    fun getAllBoreholes(): Flow<List<Borehole>> // (للاحتياط)
    @Query("SELECT * FROM boreholes WHERE id = :id")
    suspend fun getBoreholeById(id: String): Borehole?
    @Upsert
    suspend fun saveBorehole(borehole: Borehole)
    @Query("DELETE FROM boreholes WHERE id = :boreholeId")
    suspend fun deleteBorehole(boreholeId: String)


    // --- Atterberg Reports ---
    @Query("SELECT * FROM atterberg_reports ORDER BY testDate DESC")
    fun getAtterbergReports(): Flow<List<AtterbergReport>> // (لـ ReportsHub)
    @Query("SELECT * FROM atterberg_reports WHERE boreholeId = :boreholeId ORDER BY testDate DESC")
    fun getAtterbergReportsForBorehole(boreholeId: String): Flow<List<AtterbergReport>> // (لـ BoreholeDetails)
    @Query("SELECT * FROM atterberg_reports WHERE id = :id")
    suspend fun getAtterbergReportById(id: String): AtterbergReport?
    @Upsert
    suspend fun saveAtterbergReport(report: AtterbergReport)
    @Query("DELETE FROM atterberg_reports WHERE id = :reportId")
    suspend fun deleteAtterbergReport(reportId: String)

    // --- CBR Reports ---
    @Query("SELECT * FROM cbr_reports")
    fun getCBRReports(): Flow<List<CBRReport>>
    @Query("SELECT * FROM cbr_reports WHERE boreholeId = :boreholeId")
    fun getCBRReportsForBorehole(boreholeId: String): Flow<List<CBRReport>>
    @Query("SELECT * FROM cbr_reports WHERE id = :id")
    suspend fun getCBRReportById(id: String): CBRReport?
    @Upsert
    suspend fun saveCBRReport(report: CBRReport)
    @Query("DELETE FROM cbr_reports WHERE id = :reportId")
    suspend fun deleteCBRReport(reportId: String)

    // --- Sieve Analysis Reports ---
    @Query("SELECT * FROM sieve_reports ORDER BY testDate DESC")
    fun getSieveAnalysisReports(): Flow<List<SieveAnalysisReport>>
    @Query("SELECT * FROM sieve_reports WHERE boreholeId = :boreholeId ORDER BY testDate DESC")
    fun getSieveAnalysisReportsForBorehole(boreholeId: String): Flow<List<SieveAnalysisReport>>
    @Query("SELECT * FROM sieve_reports WHERE id = :id")
    suspend fun getSieveAnalysisReportById(id: String): SieveAnalysisReport?
    @Upsert
    suspend fun saveSieveAnalysisReport(report: SieveAnalysisReport)
    @Query("DELETE FROM sieve_reports WHERE id = :reportId")
    suspend fun deleteSieveAnalysisReport(reportId: String)

    // --- Custom Specifications ---
    @Query("SELECT * FROM custom_specifications WHERE isCustom = 1 ORDER BY name ASC")
    fun getCustomSpecifications(): Flow<List<Specification>>
    @Upsert
    suspend fun saveCustomSpecification(spec: Specification)
    @Query("DELETE FROM custom_specifications WHERE id = :specId")
    suspend fun deleteCustomSpecification(specId: String)

    // --- Proctor Reports ---
    @Query("SELECT * FROM proctor_reports")
    fun getProctorReports(): Flow<List<ProctorReport>>
    @Query("SELECT * FROM proctor_reports WHERE boreholeId = :boreholeId")
    fun getProctorReportsForBorehole(boreholeId: String): Flow<List<ProctorReport>>
    @Query("SELECT * FROM proctor_reports WHERE id = :id")
    suspend fun getProctorReportById(id: String): ProctorReport?
    @Upsert
    suspend fun saveProctorReport(report: ProctorReport)
    @Query("DELETE FROM proctor_reports WHERE id = :id")
    suspend fun deleteProctorReport(id: String)

    // --- Specific Gravity Reports ---
    @Query("SELECT * FROM gs_reports ORDER BY testDate DESC")
    fun getSpecificGravityReports(): Flow<List<SpecificGravityReport>>
    @Query("SELECT * FROM gs_reports WHERE boreholeId = :boreholeId ORDER BY testDate DESC")
    fun getSpecificGravityReportsForBorehole(boreholeId: String): Flow<List<SpecificGravityReport>>
    @Query("SELECT * FROM gs_reports WHERE id = :id")
    suspend fun getSpecificGravityReportById(id: String): SpecificGravityReport?
    @Upsert
    suspend fun saveSpecificGravityReport(report: SpecificGravityReport)
    @Query("DELETE FROM gs_reports WHERE id = :id")
    suspend fun deleteSpecificGravityReport(id: String)

    // --- Sand Cone Reports ---
    @Query("SELECT * FROM sand_cone_reports ORDER BY testDate DESC")
    fun getSandConeReports(): Flow<List<SandConeReport>>
    @Query("SELECT * FROM sand_cone_reports WHERE boreholeId = :boreholeId ORDER BY testDate DESC")
    fun getSandConeReportsForBorehole(boreholeId: String): Flow<List<SandConeReport>>
    @Query("SELECT * FROM sand_cone_reports WHERE id = :id")
    suspend fun getSandConeReportById(id: String): SandConeReport?
    @Upsert
    suspend fun saveSandConeReport(report: SandConeReport)
    @Query("DELETE FROM sand_cone_reports WHERE id = :id")
    suspend fun deleteSandConeReport(id: String)

    // --- LA Abrasion Reports ---
    @Query("SELECT * FROM la_abrasion_reports ORDER BY testDate DESC")
    fun getLaAbrasionReports(): Flow<List<LAAbrasionReport>>
    @Query("SELECT * FROM la_abrasion_reports WHERE boreholeId = :boreholeId ORDER BY testDate DESC")
    fun getLaAbrasionReportsForBorehole(boreholeId: String): Flow<List<LAAbrasionReport>>
    @Query("SELECT * FROM la_abrasion_reports WHERE id = :id")
    suspend fun getLAAbrasionReportById(id: String): LAAbrasionReport?
    @Upsert
    suspend fun saveLAAbrasionReport(report: LAAbrasionReport)
    @Query("DELETE FROM la_abrasion_reports WHERE id = :id")
    suspend fun deleteLAAbrasionReport(id: String)

    // --- Particle Shape Reports ---
    @Query("SELECT * FROM particle_shape_reports ORDER BY testDate DESC")
    fun getParticleShapeReports(): Flow<List<ParticleShapeReport>>
    @Query("SELECT * FROM particle_shape_reports WHERE boreholeId = :boreholeId ORDER BY testDate DESC")
    fun getParticleShapeReportsForBorehole(boreholeId: String): Flow<List<ParticleShapeReport>>
    @Query("SELECT * FROM particle_shape_reports WHERE id = :id")
    suspend fun getParticleShapeReportById(id: String): ParticleShapeReport?
    @Upsert
    suspend fun saveParticleShapeReport(report: ParticleShapeReport)
    @Query("DELETE FROM particle_shape_reports WHERE id = :id")
    suspend fun deleteParticleShapeReport(id: String)

    // --- Soundness Reports ---
    @Query("SELECT * FROM soundness_reports ORDER BY testDate DESC")
    fun getSoundnessReports(): Flow<List<SoundnessReport>>
    @Query("SELECT * FROM soundness_reports WHERE boreholeId = :boreholeId ORDER BY testDate DESC")
    fun getSoundnessReportsForBorehole(boreholeId: String): Flow<List<SoundnessReport>>
    @Query("SELECT * FROM soundness_reports WHERE id = :id")
    suspend fun getSoundnessReportById(id: String): SoundnessReport?
    @Upsert
    suspend fun saveSoundnessReport(report: SoundnessReport)
    @Query("DELETE FROM soundness_reports WHERE id = :id")
    suspend fun deleteSoundnessReport(id: String)

    // --- Clay Lumps Reports ---
    @Query("SELECT * FROM clay_lumps_reports ORDER BY testDate DESC")
    fun getClayLumpsReports(): Flow<List<ClayLumpsReport>>
    @Query("SELECT * FROM clay_lumps_reports WHERE boreholeId = :boreholeId ORDER BY testDate DESC")
    fun getClayLumpsReportsForBorehole(boreholeId: String): Flow<List<ClayLumpsReport>>
    @Query("SELECT * FROM clay_lumps_reports WHERE id = :id")
    suspend fun getClayLumpsReportById(id: String): ClayLumpsReport?
    @Upsert
    suspend fun saveClayLumpsReport(report: ClayLumpsReport)
    @Query("DELETE FROM clay_lumps_reports WHERE id = :id")
    suspend fun deleteClayLumpsReport(id: String)

    // --- Sand Equivalent Reports ---
    @Query("SELECT * FROM sand_equivalent_reports ORDER BY testDate DESC")
    fun getSandEquivalentReports(): Flow<List<SandEquivalentReport>>
    @Query("SELECT * FROM sand_equivalent_reports WHERE boreholeId = :boreholeId ORDER BY testDate DESC")
    fun getSandEquivalentReportsForBorehole(boreholeId: String): Flow<List<SandEquivalentReport>>
    @Query("SELECT * FROM sand_equivalent_reports WHERE id = :id")
    suspend fun getSandEquivalentReportById(id: String): SandEquivalentReport?
    @Upsert
    suspend fun saveSandEquivalentReport(report: SandEquivalentReport)
    @Query("DELETE FROM sand_equivalent_reports WHERE id = :id")
    suspend fun deleteSandEquivalentReport(id: String)

    // --- Resilient Modulus Reports ---
    @Query("SELECT * FROM resilient_modulus_reports ORDER BY testDate DESC")
    fun getResilientModulusReports(): Flow<List<ResilientModulusReport>>
    @Query("SELECT * FROM resilient_modulus_reports WHERE boreholeId = :boreholeId ORDER BY testDate DESC")
    fun getResilientModulusReportsForBorehole(boreholeId: String): Flow<List<ResilientModulusReport>>
    @Query("SELECT * FROM resilient_modulus_reports WHERE id = :id")
    suspend fun getResilientModulusReportById(id: String): ResilientModulusReport?
    @Upsert
    suspend fun saveResilientModulusReport(report: ResilientModulusReport)
    @Query("DELETE FROM resilient_modulus_reports WHERE id = :id")
    suspend fun deleteResilientModulusReport(id: String)

    // --- (إضافة جديدة) Oversize Correction Reports (ASTM D4718) ---
    @Query("SELECT * FROM oversize_correction_reports ORDER BY testDate DESC")
    fun getOversizeCorrectionReports(): Flow<List<OversizeCorrectionReport>>
    @Query("SELECT * FROM oversize_correction_reports WHERE boreholeId = :boreholeId ORDER BY testDate DESC")
    fun getOversizeCorrectionReportsForBorehole(boreholeId: String): Flow<List<OversizeCorrectionReport>>
    @Query("SELECT * FROM oversize_correction_reports WHERE id = :id")
    suspend fun getOversizeCorrectionReportById(id: String): OversizeCorrectionReport?
    @Upsert
    suspend fun saveOversizeCorrectionReport(report: OversizeCorrectionReport)
    @Query("DELETE FROM oversize_correction_reports WHERE id = :id")
    suspend fun deleteOversizeCorrectionReport(id: String)
}