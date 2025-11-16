package com.example.soillab.data

import com.example.soillab.aggquality.ClayLumpsReport
import com.example.soillab.aggquality.LAAbrasionReport
import com.example.soillab.aggquality.ParticleShapeReport
import com.example.soillab.aggquality.SandEquivalentReport
import com.example.soillab.aggquality.SoundnessReport
import com.example.soillab.aggregate.AggregateSgReport
import com.example.soillab.aggregate.UnitWeightReport
import com.example.soillab.cbr.CBRReport
import com.example.soillab.consolidation.ConsolidationTestReport
import com.example.soillab.correction.OversizeCorrectionReport
import com.example.soillab.dcp.DcpReport
import com.example.soillab.directshear.DirectShearReport
import com.example.soillab.directshear.TriaxialTestReport
import com.example.soillab.directshear.UnconfinedTestReport
import com.example.soillab.fielddensity.SandConeReport
import com.example.soillab.fwd.FwdReport
import com.example.soillab.hydrometer.HydrometerReport
import com.example.soillab.liquidlimittest.AtterbergReport
import com.example.soillab.permeability.PermeabilityReport
import com.example.soillab.proctor.ProctorReport
import com.example.soillab.resilientmodulus.ResilientModulusReport
import com.example.soillab.sieveanalysis.SieveAnalysisReport
import com.example.soillab.specificgravity.SpecificGravityReport
import com.example.soillab.strength.MaterialStrengthReport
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
    suspend fun insertBorehole(borehole: Borehole)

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

    // --- (إضافة جديدة) Hydrometer Reports ---
    val hydrometerReports: Flow<List<HydrometerReport>>
    fun getHydrometerReportsForBorehole(boreholeId: String): Flow<List<HydrometerReport>>
    suspend fun saveHydrometerReport(report: HydrometerReport)
    suspend fun getHydrometerReportById(id: String): HydrometerReport?
    suspend fun deleteHydrometerReport(id: String)

    // --- (إضافة جديدة) Permeability Reports ---
    val permeabilityReports: Flow<List<PermeabilityReport>>
    fun getPermeabilityReportsForBorehole(boreholeId: String): Flow<List<PermeabilityReport>>
    suspend fun savePermeabilityReport(report: PermeabilityReport)
    suspend fun getPermeabilityReportById(id: String): PermeabilityReport?
    suspend fun deletePermeabilityReport(id: String)

    // --- (إضافة جديدة) Dcp Reports ---
    val dcpReports: Flow<List<DcpReport>>
    fun getDcpReportsForBorehole(boreholeId: String): Flow<List<DcpReport>>
    suspend fun saveDcpReport(report: DcpReport)
    suspend fun getDcpReportById(id: String): DcpReport?
    suspend fun deleteDcpReport(id: String)

    // --- (إضافة جديدة) MaterialStrength Reports ---
    val materialStrengthReports: Flow<List<MaterialStrengthReport>>
    fun getMaterialStrengthReportsForBorehole(boreholeId: String): Flow<List<MaterialStrengthReport>>
    suspend fun saveMaterialStrengthReport(report: MaterialStrengthReport)
    suspend fun getMaterialStrengthReportById(id: String): MaterialStrengthReport?
    suspend fun deleteMaterialStrengthReport(id: String)

    // --- (إضافة جديدة) Fwd Reports ---
    val fwdReports: Flow<List<FwdReport>>
    fun getFwdReportsForProject(projectId: String): Flow<List<FwdReport>>
    suspend fun saveFwdReport(report: FwdReport)
    suspend fun getFwdReportById(id: String): FwdReport?
    suspend fun deleteFwdReport(id: String)

    // --- (إضافة جديدة) AggregateSg Reports ---
    val aggregateSgReports: Flow<List<AggregateSgReport>>
    fun getAggregateSgReportsForBorehole(boreholeId: String): Flow<List<AggregateSgReport>>
    suspend fun saveAggregateSgReport(report: AggregateSgReport)
    suspend fun getAggregateSgReportById(id: String): AggregateSgReport?
    suspend fun deleteAggregateSgReport(id: String)

    // --- (إضافة جديدة) UnitWeight Reports ---
    val unitWeightReports: Flow<List<UnitWeightReport>>
    fun getUnitWeightReportsForBorehole(boreholeId: String): Flow<List<UnitWeightReport>>
    suspend fun saveUnitWeightReport(report: UnitWeightReport)
    suspend fun getUnitWeightReportById(id: String): UnitWeightReport?
    suspend fun deleteUnitWeightReport(id: String)
}