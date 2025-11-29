package com.example.soillab.reports

import androidx.room.*
import kotlinx.coroutines.flow.Flow

// =========================================================================
// 📥 استيراد نماذج التقارير
// =========================================================================

// 1. Classification
import com.example.soillab.liquidlimittest.AtterbergReport
import com.example.soillab.sieveanalysis.SieveAnalysisReport
import com.example.soillab.hydrometer.HydrometerReport
import com.example.soillab.specificgravity.SpecificGravityReport

// 2. Compaction & Density
import com.example.soillab.proctor.ProctorReport
import com.example.soillab.fielddensity.SandConeReport
import com.example.soillab.cbr.CBRReport
import com.example.soillab.dcp.DcpReport
import com.example.soillab.correction.OversizeCorrectionReport

// 3. Strength & Geotech
import com.example.soillab.directshear.DirectShearReport
import com.example.soillab.directshear.TriaxialTestReport
import com.example.soillab.directshear.UnconfinedTestReport
import com.example.soillab.consolidation.ConsolidationTestReport
import com.example.soillab.permeability.PermeabilityReport
import com.example.soillab.strength.MaterialStrengthReport
import com.example.soillab.resilientmodulus.ResilientModulusReport
import com.example.soillab.fwd.FwdReport

// 4. Aggregate & Asphalt
import com.example.soillab.aggregate.AggregateSgReport
import com.example.soillab.aggregate.UnitWeightReport
import com.example.soillab.aggquality.ClayLumpsReport
import com.example.soillab.aggquality.LAAbrasionReport
import com.example.soillab.aggquality.ParticleShapeReport
import com.example.soillab.aggquality.SandEquivalentReport
import com.example.soillab.aggquality.SoundnessReport
import com.example.soillab.project.Project // ADDED IMPORT
import com.example.soillab.project.Borehole // ADDED IMPORT
import com.example.soillab.reports.Specification // ADDED IMPORT
import com.example.soillab.reports.ReportSummary // ADDED IMPORT

@Dao
interface ReportDao {

    // ==========================================
    // 1. المشاريع والجسات (Projects & Boreholes)
    // ==========================================

    @Query("SELECT * FROM projects ORDER BY dateCreated DESC")
    fun getAllProjects(): Flow<List<Project>>

    @Query("SELECT * FROM sieve_reports WHERE boreholeId = :boreholeId ORDER BY createdAt DESC")
    fun getSieveReportsForBorehole(boreholeId: String): Flow<List<SieveAnalysisReport>>

    @Query("SELECT * FROM sieve_reports WHERE id = :id")
    suspend fun getSieveReportById(id: String): SieveAnalysisReport?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSieveReport(report: SieveAnalysisReport)

    @Delete
    suspend fun deleteSieveReport(report: SieveAnalysisReport)

    @Query("SELECT * FROM projects WHERE id = :id")
    suspend fun getProjectById(id: String): Project?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProject(project: Project)

    @Delete
    suspend fun deleteProject(project: Project)

    @Query("DELETE FROM projects WHERE id = :projectId")
    suspend fun deleteProjectById(projectId: String)

    @Query("SELECT * FROM boreholes WHERE projectId = :projectId ORDER BY dateCreated DESC")
    fun getBoreholesForProject(projectId: String): Flow<List<Borehole>>

    @Query("SELECT * FROM boreholes ORDER BY dateCreated DESC")
    fun getAllBoreholes(): Flow<List<Borehole>>

    @Query("SELECT * FROM boreholes WHERE id = :id")
    fun getBoreholeFlow(id: String): Flow<Borehole?>

    @Query("SELECT * FROM boreholes WHERE id = :id")
    suspend fun getBoreholeById(id: String): Borehole?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBorehole(borehole: Borehole)

    @Update
    suspend fun updateBorehole(borehole: Borehole)

    @Delete
    suspend fun deleteBorehole(borehole: Borehole)

    @Query("DELETE FROM boreholes WHERE id = :boreholeId")
    suspend fun deleteBoreholeById(boreholeId: String)

    // ==========================================
    // 2. المواصفات المخصصة (Specifications)
    // ==========================================

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomSpec(spec: Specification)

    @Delete
    suspend fun deleteCustomSpec(spec: Specification)

    @Query("SELECT * FROM custom_specifications WHERE isCustom = 1 ORDER BY name ASC")
    fun getAllCustomSpecs(): Flow<List<Specification>>

    // ==========================================
    // 3. ملخصات التقارير (Report Summaries)
    // ==========================================

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReportSummary(summary: ReportSummary)

    @Query("DELETE FROM report_summaries WHERE reportId = :reportId")
    suspend fun deleteReportSummary(reportId: String)

    @Query("SELECT * FROM report_summaries WHERE boreholeId = :boreholeId ORDER BY testDate DESC")
    fun getReportSummariesForBorehole(boreholeId: String): Flow<List<ReportSummary>>

    @Query("SELECT * FROM report_summaries ORDER BY testDate DESC LIMIT 100")
    fun getAllRecentSummaries(): Flow<List<ReportSummary>>

    @Query("""
        SELECT * FROM report_summaries 
        WHERE sampleNo LIKE '%' || :query || '%' 
        OR summaryText LIKE '%' || :query || '%' 
        OR testDate LIKE '%' || :query || '%'
    """)
    fun searchReports(query: String): Flow<List<ReportSummary>>

    // ==========================================
    // 4. التقارير التفصيلية (Report Entities)
    // ==========================================

    // --- Atterberg Limits ---
    @Query("SELECT * FROM atterberg_reports WHERE boreholeId = :boreholeId")
    fun getAtterbergReportsForBorehole(boreholeId: String): Flow<List<AtterbergReport>>
    @Query("SELECT * FROM atterberg_reports ORDER BY testDate DESC")
    fun getAllAtterbergReports(): Flow<List<AtterbergReport>>
    @Query("SELECT * FROM atterberg_reports WHERE id = :id")
    suspend fun getAtterbergReport(id: String): AtterbergReport?
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAtterbergReport(report: AtterbergReport)
    @Delete
    suspend fun deleteAtterbergReport(report: AtterbergReport)
    @Query("DELETE FROM atterberg_reports WHERE id = :id")
    suspend fun deleteAtterbergReportById(id: String)

    // --- Sieve Analysis ---
    @Query("SELECT * FROM sieve_reports WHERE boreholeId = :boreholeId")
    fun getSieveAnalysisReportsForBorehole(boreholeId: String): Flow<List<SieveAnalysisReport>>

    // ✅ تحسين: الترتيب حسب تاريخ الإنشاء لضمان الدقة
    @Query("SELECT * FROM sieve_reports ORDER BY createdAt DESC")
    fun getAllSieveAnalysisReports(): Flow<List<SieveAnalysisReport>>



    @Query("SELECT * FROM sieve_reports WHERE id = :id")
    suspend fun getSieveAnalysisReportById(id: String): SieveAnalysisReport?
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSieveAnalysisReport(report: SieveAnalysisReport)
    @Delete
    suspend fun deleteSieveAnalysisReport(report: SieveAnalysisReport)
    @Query("DELETE FROM sieve_reports WHERE id = :id")
    suspend fun deleteSieveReportById(id: String)

    // --- Proctor ---
    @Query("SELECT * FROM proctor_reports WHERE boreholeId = :boreholeId")
    fun getProctorReportsForBorehole(boreholeId: String): Flow<List<ProctorReport>>
    @Query("SELECT * FROM proctor_reports ORDER BY testDate DESC")
    fun getAllProctorReports(): Flow<List<ProctorReport>>
    @Query("SELECT * FROM proctor_reports WHERE id = :id")
    suspend fun getProctorReport(id: String): ProctorReport?
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProctorReport(report: ProctorReport)
    @Delete
    suspend fun deleteProctorReport(report: ProctorReport)
    @Query("DELETE FROM proctor_reports WHERE id = :id")
    suspend fun deleteProctorReportById(id: String)

    // --- CBR ---
    @Query("SELECT * FROM cbr_reports WHERE boreholeId = :boreholeId")
    fun getCBRReportsForBorehole(boreholeId: String): Flow<List<CBRReport>>
    @Query("SELECT * FROM cbr_reports ORDER BY testDate DESC")
    fun getAllCbrReports(): Flow<List<CBRReport>>
    @Query("SELECT * FROM cbr_reports WHERE id = :id")
    suspend fun getCbrReport(id: String): CBRReport?
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCbrReport(report: CBRReport)
    @Delete
    suspend fun deleteCbrReport(report: CBRReport)
    @Query("DELETE FROM cbr_reports WHERE id = :id")
    suspend fun deleteCbrReportById(id: String)

    // --- Sand Cone ---
    @Query("SELECT * FROM sand_cone_reports WHERE boreholeId = :boreholeId")
    fun getSandConeReportsForBorehole(boreholeId: String): Flow<List<SandConeReport>>
    @Query("SELECT * FROM sand_cone_reports ORDER BY testDate DESC")
    fun getAllSandConeReports(): Flow<List<SandConeReport>>
    @Query("SELECT * FROM sand_cone_reports WHERE id = :id")
    suspend fun getSandConeReport(id: String?): SandConeReport?
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSandConeReport(report: SandConeReport)
    @Delete
    suspend fun deleteSandConeReport(report: SandConeReport)
    @Query("DELETE FROM sand_cone_reports WHERE id = :id")
    suspend fun deleteSandConeReportById(id: String)

    // --- Specific Gravity ---
    @Query("SELECT * FROM gs_reports WHERE boreholeId = :boreholeId")
    fun getSpecificGravityReportsForBorehole(boreholeId: String): Flow<List<SpecificGravityReport>>
    @Query("SELECT * FROM gs_reports ORDER BY testDate DESC")
    fun getAllSpecificGravityReports(): Flow<List<SpecificGravityReport>>
    @Query("SELECT * FROM gs_reports WHERE id = :id")
    suspend fun getSpecificGravityReport(id: String): SpecificGravityReport?
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSpecificGravityReport(report: SpecificGravityReport)
    @Delete
    suspend fun deleteSpecificGravityReport(report: SpecificGravityReport)
    @Query("DELETE FROM gs_reports WHERE id = :id")
    suspend fun deleteSpecificGravityReportById(id: String)

    // --- Aggregate SG ---
    @Query("SELECT * FROM aggregate_sg_reports WHERE boreholeId = :boreholeId")
    fun getAggregateSgReportsForBorehole(boreholeId: String): Flow<List<AggregateSgReport>>
    @Query("SELECT * FROM aggregate_sg_reports ORDER BY testDate DESC")
    fun getAllAggregateSgReports(): Flow<List<AggregateSgReport>>
    @Query("SELECT * FROM aggregate_sg_reports WHERE id = :id")
    suspend fun getAggregateSgReportById(id: String): AggregateSgReport?
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAggregateSgReport(report: AggregateSgReport)
    @Delete
    suspend fun deleteAggregateSgReport(report: AggregateSgReport)
    @Query("DELETE FROM aggregate_sg_reports WHERE id = :id")
    suspend fun deleteAggregateSgReportById(id: String)

    // --- Unit Weight ---
    @Query("SELECT * FROM unit_weight_reports WHERE boreholeId = :boreholeId")
    fun getUnitWeightReportsForBorehole(boreholeId: String): Flow<List<UnitWeightReport>>
    @Query("SELECT * FROM unit_weight_reports ORDER BY testDate DESC")
    fun getAllUnitWeightReports(): Flow<List<UnitWeightReport>>
    @Query("SELECT * FROM unit_weight_reports WHERE id = :id")
    suspend fun getUnitWeightReportById(id: String): UnitWeightReport?
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUnitWeightReport(report: UnitWeightReport)
    @Delete
    suspend fun deleteUnitWeightReport(report: UnitWeightReport)
    @Query("DELETE FROM unit_weight_reports WHERE id = :id")
    suspend fun deleteUnitWeightReportById(id: String)

    // --- Hydrometer ---
    @Query("SELECT * FROM hydrometer_reports WHERE boreholeId = :boreholeId")
    fun getHydrometerReportsForBorehole(boreholeId: String): Flow<List<HydrometerReport>>
    @Query("SELECT * FROM hydrometer_reports ORDER BY testDate DESC")
    fun getAllHydrometerReports(): Flow<List<HydrometerReport>>
    @Query("SELECT * FROM hydrometer_reports WHERE id = :id")
    suspend fun getHydrometerReportById(id: String?): HydrometerReport?
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHydrometerReport(report: HydrometerReport)
    @Delete
    suspend fun deleteHydrometerReport(report: HydrometerReport)
    @Query("DELETE FROM hydrometer_reports WHERE id = :id")
    suspend fun deleteHydrometerReportById(id: String)

    // --- Unconfined ---
    @Query("SELECT * FROM unconfined_reports WHERE boreholeId = :boreholeId")
    fun getUnconfinedTestReportsForBorehole(boreholeId: String): Flow<List<UnconfinedTestReport>>
    @Query("SELECT * FROM unconfined_reports ORDER BY testDate DESC")
    fun getAllUnconfinedTestReports(): Flow<List<UnconfinedTestReport>>
    @Query("SELECT * FROM unconfined_reports WHERE id = :id")
    suspend fun getUnconfinedTestReport(id: String): UnconfinedTestReport?
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUnconfinedTestReport(report: UnconfinedTestReport)
    @Delete
    suspend fun deleteUnconfinedTestReport(report: UnconfinedTestReport)
    @Query("DELETE FROM unconfined_reports WHERE id = :id")
    suspend fun deleteUnconfinedReportById(id: String)

    // --- Direct Shear ---
    @Query("SELECT * FROM direct_shear_reports WHERE boreholeId = :boreholeId")
    fun getDirectShearReportsForBorehole(boreholeId: String): Flow<List<DirectShearReport>>
    @Query("SELECT * FROM direct_shear_reports ORDER BY testDate DESC")
    fun getAllDirectShearReports(): Flow<List<DirectShearReport>>
    @Query("SELECT * FROM direct_shear_reports WHERE id = :id")
    suspend fun getDirectShearReport(id: String): DirectShearReport?
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDirectShearReport(report: DirectShearReport)
    @Delete
    suspend fun deleteDirectShearReport(report: DirectShearReport)
    @Query("DELETE FROM direct_shear_reports WHERE id = :id")
    suspend fun deleteDirectShearReportById(id: String)

    // --- Triaxial ---
    @Query("SELECT * FROM triaxial_reports WHERE boreholeId = :boreholeId")
    fun getTriaxialTestReportsForBorehole(boreholeId: String): Flow<List<TriaxialTestReport>>
    @Query("SELECT * FROM triaxial_reports ORDER BY testDate DESC")
    fun getAllTriaxialTestReports(): Flow<List<TriaxialTestReport>>
    @Query("SELECT * FROM triaxial_reports WHERE id = :id")
    suspend fun getTriaxialTestReport(id: String): TriaxialTestReport?
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTriaxialTestReport(report: TriaxialTestReport)
    @Delete
    suspend fun deleteTriaxialTestReport(report: TriaxialTestReport)
    @Query("DELETE FROM triaxial_reports WHERE id = :id")
    suspend fun deleteTriaxialReportById(id: String)

    // --- Consolidation ---
    @Query("SELECT * FROM consolidation_reports WHERE boreholeId = :boreholeId")
    fun getConsolidationTestReportsForBorehole(boreholeId: String): Flow<List<ConsolidationTestReport>>
    @Query("SELECT * FROM consolidation_reports ORDER BY testDate DESC")
    fun getAllConsolidationTestReports(): Flow<List<ConsolidationTestReport>>
    @Query("SELECT * FROM consolidation_reports WHERE id = :id")
    suspend fun getConsolidationTestReport(id: String): ConsolidationTestReport?
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConsolidationTestReport(report: ConsolidationTestReport)
    @Delete
    suspend fun deleteConsolidationTestReport(report: ConsolidationTestReport)
    @Query("DELETE FROM consolidation_reports WHERE id = :id")
    suspend fun deleteConsolidationReportById(id: String)

    // --- Material Strength ---
    @Query("SELECT * FROM material_strength_reports WHERE boreholeId = :boreholeId")
    fun getMaterialStrengthReportsForBorehole(boreholeId: String): Flow<List<MaterialStrengthReport>>
    @Query("SELECT * FROM material_strength_reports ORDER BY testDate DESC")
    fun getAllMaterialStrengthReports(): Flow<List<MaterialStrengthReport>>
    @Query("SELECT * FROM material_strength_reports WHERE id = :id")
    suspend fun getMaterialStrengthReportById(id: String): MaterialStrengthReport?
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMaterialStrengthReport(report: MaterialStrengthReport)
    @Delete
    suspend fun deleteMaterialStrengthReport(report: MaterialStrengthReport)
    @Query("DELETE FROM material_strength_reports WHERE id = :id")
    suspend fun deleteMaterialStrengthReportById(id: String)

    // --- Permeability ---
    @Query("SELECT * FROM permeability_reports WHERE boreholeId = :boreholeId")
    fun getPermeabilityReportsForBorehole(boreholeId: String): Flow<List<PermeabilityReport>>
    @Query("SELECT * FROM permeability_reports ORDER BY testDate DESC")
    fun getAllPermeabilityReports(): Flow<List<PermeabilityReport>>
    @Query("SELECT * FROM permeability_reports WHERE id = :id")
    suspend fun getPermeabilityReportById(id: String): PermeabilityReport?
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPermeabilityReport(report: PermeabilityReport)
    @Delete
    suspend fun deletePermeabilityReport(report: PermeabilityReport)
    @Query("DELETE FROM permeability_reports WHERE id = :id")
    suspend fun deletePermeabilityReportById(id: String)

    // --- Clay Lumps ---
    @Query("SELECT * FROM clay_lumps_reports WHERE boreholeId = :boreholeId")
    fun getClayLumpsReportsForBorehole(boreholeId: String): Flow<List<ClayLumpsReport>>
    @Query("SELECT * FROM clay_lumps_reports ORDER BY testDate DESC")
    fun getAllClayLumpsReports(): Flow<List<ClayLumpsReport>>
    @Query("SELECT * FROM clay_lumps_reports WHERE id = :id")
    suspend fun getClayLumpsReport(id: String): ClayLumpsReport?
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClayLumpsReport(report: ClayLumpsReport)
    @Delete
    suspend fun deleteClayLumpsReport(report: ClayLumpsReport)
    @Query("DELETE FROM clay_lumps_reports WHERE id = :id")
    suspend fun deleteClayLumpsReportById(id: String)

    // --- LA Abrasion ---
    @Query("SELECT * FROM la_abrasion_reports WHERE boreholeId = :boreholeId")
    fun getLaAbrasionReportsForBorehole(boreholeId: String): Flow<List<LAAbrasionReport>>
    @Query("SELECT * FROM la_abrasion_reports ORDER BY testDate DESC")
    fun getAllLAAbrasionReports(): Flow<List<LAAbrasionReport>>
    @Query("SELECT * FROM la_abrasion_reports WHERE id = :id")
    suspend fun getLAAbrasionReport(id: String): LAAbrasionReport?
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLAAbrasionReport(report: LAAbrasionReport)
    @Delete
    suspend fun deleteLAAbrasionReport(report: LAAbrasionReport)
    @Query("DELETE FROM la_abrasion_reports WHERE id = :id")
    suspend fun deleteLAAbrasionReportById(id: String)

    // --- Particle Shape ---
    @Query("SELECT * FROM particle_shape_reports WHERE boreholeId = :boreholeId")
    fun getParticleShapeReportsForBorehole(boreholeId: String): Flow<List<ParticleShapeReport>>
    @Query("SELECT * FROM particle_shape_reports ORDER BY testDate DESC")
    fun getAllParticleShapeReports(): Flow<List<ParticleShapeReport>>
    @Query("SELECT * FROM particle_shape_reports WHERE id = :id")
    suspend fun getParticleShapeReport(id: String): ParticleShapeReport?
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertParticleShapeReport(report: ParticleShapeReport)
    @Delete
    suspend fun deleteParticleShapeReport(report: ParticleShapeReport)
    @Query("DELETE FROM particle_shape_reports WHERE id = :id")
    suspend fun deleteParticleShapeReportById(id: String)

    // --- Sand Equivalent ---
    @Query("SELECT * FROM sand_equivalent_reports WHERE boreholeId = :boreholeId")
    fun getSandEquivalentReportsForBorehole(boreholeId: String): Flow<List<SandEquivalentReport>>
    @Query("SELECT * FROM sand_equivalent_reports ORDER BY testDate DESC")
    fun getAllSandEquivalentReports(): Flow<List<SandEquivalentReport>>
    @Query("SELECT * FROM sand_equivalent_reports WHERE id = :id")
    suspend fun getSandEquivalentReport(id: String): SandEquivalentReport?
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSandEquivalentReport(report: SandEquivalentReport)
    @Delete
    suspend fun deleteSandEquivalentReport(report: SandEquivalentReport)
    @Query("DELETE FROM sand_equivalent_reports WHERE id = :id")
    suspend fun deleteSandEquivalentReportById(id: String)

    // --- Soundness ---
    @Query("SELECT * FROM soundness_reports WHERE boreholeId = :boreholeId")
    fun getSoundnessReportsForBorehole(boreholeId: String): Flow<List<SoundnessReport>>
    @Query("SELECT * FROM soundness_reports ORDER BY testDate DESC")
    fun getAllSoundnessReports(): Flow<List<SoundnessReport>>
    @Query("SELECT * FROM soundness_reports WHERE id = :id")
    suspend fun getSoundnessReport(id: String): SoundnessReport?
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSoundnessReport(report: SoundnessReport)
    @Delete
    suspend fun deleteSoundnessReport(report: SoundnessReport)
    @Query("DELETE FROM soundness_reports WHERE id = :id")
    suspend fun deleteSoundnessReportById(id: String)

    // --- DCP ---
    @Query("SELECT * FROM dcp_reports WHERE boreholeId = :boreholeId")
    fun getDcpReportsForBorehole(boreholeId: String): Flow<List<DcpReport>>
    @Query("SELECT * FROM dcp_reports ORDER BY testDate DESC")
    fun getAllDcpReports(): Flow<List<DcpReport>>
    @Query("SELECT * FROM dcp_reports WHERE id = :id")
    suspend fun getDcpReportById(id: String): DcpReport?
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDcpReport(report: DcpReport)
    @Delete
    suspend fun deleteDcpReport(report: DcpReport)
    @Query("DELETE FROM dcp_reports WHERE id = :id")
    suspend fun deleteDCPReportById(id: String)

    // --- FWD ---
    @Query("SELECT * FROM fwd_reports WHERE projectId = :projectId")
    fun getFwdReportsForProject(projectId: String): Flow<List<FwdReport>>
    @Query("SELECT * FROM fwd_reports ORDER BY testDate DESC")
    fun getAllFwdReports(): Flow<List<FwdReport>>
    @Query("SELECT * FROM fwd_reports WHERE id = :id")
    suspend fun getFwdReportById(id: String): FwdReport?
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFwdReport(report: FwdReport)
    @Delete
    suspend fun deleteFwdReport(report: FwdReport)
    @Query("DELETE FROM fwd_reports WHERE id = :id")
    suspend fun deleteFWDReportById(id: String)

    // --- Oversize Correction ---
    @Query("SELECT * FROM oversize_correction_reports WHERE boreholeId = :boreholeId")
    fun getOversizeCorrectionReportsForBorehole(boreholeId: String): Flow<List<OversizeCorrectionReport>>
    @Query("SELECT * FROM oversize_correction_reports ORDER BY testDate DESC")
    fun getAllOversizeCorrectionReports(): Flow<List<OversizeCorrectionReport>>
    @Query("SELECT * FROM oversize_correction_reports WHERE id = :id")
    suspend fun getOversizeCorrectionReport(id: String): OversizeCorrectionReport?
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOversizeCorrectionReport(report: OversizeCorrectionReport)
    @Delete
    suspend fun deleteOversizeCorrectionReport(report: OversizeCorrectionReport)
    @Query("DELETE FROM oversize_correction_reports WHERE id = :id")
    suspend fun deleteOversizeCorrectionReportById(id: String)

    // --- Resilient Modulus ---
    @Query("SELECT * FROM resilient_modulus_reports WHERE boreholeId = :boreholeId")
    fun getResilientModulusReportsForBorehole(boreholeId: String): Flow<List<ResilientModulusReport>>
    @Query("SELECT * FROM resilient_modulus_reports ORDER BY testDate DESC")
    fun getAllResilientModulusReports(): Flow<List<ResilientModulusReport>>
    @Query("SELECT * FROM resilient_modulus_reports WHERE id = :id")
    suspend fun getResilientModulusReport(id: String): ResilientModulusReport?
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertResilientModulusReport(report: ResilientModulusReport)
    @Delete
    suspend fun deleteResilientModulusReport(report: ResilientModulusReport)
    @Query("DELETE FROM resilient_modulus_reports WHERE id = :id")
    suspend fun deleteResilientModulusReportById(id: String)
}