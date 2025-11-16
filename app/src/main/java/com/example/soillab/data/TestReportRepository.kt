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
 * التنفيذ الفعلي لـ IReportRepository.
 * (محدث ليشمل جميع دوال الاختبارات الجديدة)
 */
class TestReportRepository(private val reportDao: ReportDao) : IReportRepository {

    // --- Projects ---
    override val projects: Flow<List<Project>>
        get() = reportDao.getAllProjects()

    override suspend fun saveProject(project: Project) {
        reportDao.insertProject(project)
    }

    override suspend fun insertBorehole(borehole: Borehole) = reportDao.insertBorehole(borehole)



    override suspend fun getProjectById(id: String): Project? {
        return reportDao.getProjectById(id)
    }

    override suspend fun deleteProject(projectId: String) {
        // سيقوم Room بحذف الجسّات والتقارير المرتبطة (onDelete = CASCADE)
        reportDao.deleteProjectById(projectId)
    }

    // --- Boreholes ---
    override val boreholes: Flow<List<Borehole>>
        get() = reportDao.getAllBoreholes()

    // 🟢 (تصحيح) إزالة 'suspend'
    override fun getBoreholesForProject(projectId: String): Flow<List<Borehole>> {
        return reportDao.getBoreholesForProject(projectId)
    }

    override suspend fun saveBorehole(borehole: Borehole) {
        reportDao.insertBorehole(borehole)
    }

    override suspend fun getBoreholeById(id: String): Borehole? {
        return reportDao.getBoreholeById(id)
    }

    override suspend fun deleteBorehole(boreholeId: String) {
        // TODO: حذف التقارير المرتبطة يدوياً إذا لم يتم إعداد onCascade
        reportDao.deleteBoreholeById(boreholeId)
    }


    // --- Atterberg Reports ---
    override val atterbergReports: Flow<List<AtterbergReport>>
        get() = reportDao.getAllAtterbergReports()

    override fun getAtterbergReportsForBorehole(boreholeId: String): Flow<List<AtterbergReport>> {
        return reportDao.getAtterbergReportsForBorehole(boreholeId)
    }

    override suspend fun getAtterbergReportById(id: String): AtterbergReport? {
        return reportDao.getAtterbergReport(id)
    }

    override suspend fun saveAtterbergReport(report: AtterbergReport) {
        reportDao.insertAtterbergReport(report)
    }

    override suspend fun deleteAtterbergReport(reportId: String) {
        val report = reportDao.getAtterbergReport(reportId)
        report?.let { reportDao.deleteAtterbergReport(it) }
    }

    // --- CBR Reports ---
    override val cbrReports: Flow<List<CBRReport>>
        get() = reportDao.getAllCbrReports()

    override fun getCBRReportsForBorehole(boreholeId: String): Flow<List<CBRReport>> {
        return reportDao.getCBRReportsForBorehole(boreholeId)
    }

    override suspend fun getCBRReportById(id: String): CBRReport? {
        return reportDao.getCbrReport(id)
    }

    override suspend fun saveCBRReport(report: CBRReport) {
        reportDao.insertCbrReport(report)
    }

    override suspend fun deleteCBRReport(reportId: String) {
        val report = reportDao.getCbrReport(reportId)
        report?.let { reportDao.deleteCbrReport(it) }
    }

    // --- Sieve Analysis Reports ---
    override val sieveAnalysisReports: Flow<List<SieveAnalysisReport>>
        get() = reportDao.getAllSieveAnalysisReports()

    override fun getSieveAnalysisReportsForBorehole(boreholeId: String): Flow<List<SieveAnalysisReport>> {
        return reportDao.getSieveAnalysisReportsForBorehole(boreholeId)
    }

    override suspend fun getSieveAnalysisReportById(id: String): SieveAnalysisReport? {
        return reportDao.getSieveAnalysisReportById(id)
    }

    override suspend fun saveSieveAnalysisReport(report: SieveAnalysisReport) {
        reportDao.insertSieveAnalysisReport(report)
    }

    override suspend fun deleteSieveAnalysisReport(reportId: String) {
        val report = reportDao.getSieveAnalysisReportById(reportId)
        report?.let { reportDao.deleteSieveAnalysisReport(it) }
    }

    // --- Custom Specifications ---
    override val customSpecifications: Flow<List<Specification>>
        get() = reportDao.getAllCustomSpecs()

    override suspend fun saveCustomSpecification(spec: Specification) {
        reportDao.insertCustomSpec(spec)
    }

    override suspend fun deleteCustomSpecification(specId: String) {
        val spec = reportDao.getCustomSpecById(specId)
        spec?.let { reportDao.deleteCustomSpec(it) }
    }

    // --- Proctor Reports ---
    override val proctorReports: Flow<List<ProctorReport>>
        get() = reportDao.getAllProctorReports()

    override fun getProctorReportsForBorehole(boreholeId: String): Flow<List<ProctorReport>> {
        return reportDao.getProctorReportsForBorehole(boreholeId)
    }

    override suspend fun saveProctorReport(report: ProctorReport) {
        reportDao.insertProctorReport(report)
    }

    override suspend fun getProctorReportById(id: String): ProctorReport? {
        return reportDao.getProctorReport(id)
    }

    override suspend fun deleteProctorReport(id: String) {
        val report = reportDao.getProctorReport(id)
        report?.let { reportDao.deleteProctorReport(it) }
    }

    // --- Specific Gravity Reports ---
    override val specificGravityReports: Flow<List<SpecificGravityReport>>
        get() = reportDao.getAllSpecificGravityReports()

    override fun getSpecificGravityReportsForBorehole(boreholeId: String): Flow<List<SpecificGravityReport>> {
        return reportDao.getSpecificGravityReportsForBorehole(boreholeId)
    }

    override suspend fun saveSpecificGravityReport(report: SpecificGravityReport) {
        reportDao.insertSpecificGravityReport(report)
    }

    override suspend fun getSpecificGravityReportById(id: String): SpecificGravityReport? {
        return reportDao.getSpecificGravityReport(id)
    }

    override suspend fun deleteSpecificGravityReport(id: String) {
        val report = reportDao.getSpecificGravityReport(id)
        report?.let { reportDao.deleteSpecificGravityReport(it) }
    }

    // --- Sand Cone Reports ---
    override val sandConeReports: Flow<List<SandConeReport>>
        get() = reportDao.getAllSandConeReports()

    override fun getSandConeReportsForBorehole(boreholeId: String): Flow<List<SandConeReport>> {
        return reportDao.getSandConeReportsForBorehole(boreholeId)
    }

    override suspend fun saveSandConeReport(report: SandConeReport) =
        reportDao.insertSandConeReport(report)

    override suspend fun getSandConeReportById(id: String): SandConeReport? {
        return reportDao.getSandConeReport(id)
    }

    override suspend fun deleteSandConeReport(id: String) {
        val report = reportDao.getSandConeReport(id)
        report?.let { reportDao.deleteSandConeReport(it) }
    }

    // --- LA Abrasion Reports ---
    override val laAbrasionReports: Flow<List<LAAbrasionReport>>
        get() = reportDao.getAllLAAbrasionReports()

    override fun getLaAbrasionReportsForBorehole(boreholeId: String): Flow<List<LAAbrasionReport>> {
        return reportDao.getLaAbrasionReportsForBorehole(boreholeId)
    }

    override suspend fun saveLAAbrasionReport(report: LAAbrasionReport) {
        reportDao.insertLAAbrasionReport(report)
    }

    override suspend fun getLAAbrasionReportById(id: String): LAAbrasionReport? {
        return reportDao.getLAAbrasionReport(id)
    }

    override suspend fun deleteLAAbrasionReport(id: String) {
        val report = reportDao.getLAAbrasionReport(id)
        report?.let { reportDao.deleteLAAbrasionReport(it) }
    }

    // --- Particle Shape Reports ---
    override val particleShapeReports: Flow<List<ParticleShapeReport>>
        get() = reportDao.getAllParticleShapeReports()

    override fun getParticleShapeReportsForBorehole(boreholeId: String): Flow<List<ParticleShapeReport>> {
        return reportDao.getParticleShapeReportsForBorehole(boreholeId)
    }

    override suspend fun saveParticleShapeReport(report: ParticleShapeReport) {
        reportDao.insertParticleShapeReport(report)
    }

    override suspend fun getParticleShapeReportById(id: String): ParticleShapeReport? {
        return reportDao.getParticleShapeReport(id)
    }

    override suspend fun deleteParticleShapeReport(id: String) {
        val report = reportDao.getParticleShapeReport(id)
        report?.let { reportDao.deleteParticleShapeReport(it) }
    }

    // --- Soundness Reports ---
    override val soundnessReports: Flow<List<SoundnessReport>>
        get() = reportDao.getAllSoundnessReports()

    override fun getSoundnessReportsForBorehole(boreholeId: String): Flow<List<SoundnessReport>> {
        return reportDao.getSoundnessReportsForBorehole(boreholeId)
    }

    override suspend fun saveSoundnessReport(report: SoundnessReport) {
        reportDao.insertSoundnessReport(report)
    }

    override suspend fun getSoundnessReportById(id: String): SoundnessReport? {
        return reportDao.getSoundnessReport(id)
    }

    override suspend fun deleteSoundnessReport(id: String) {
        val report = reportDao.getSoundnessReport(id)
        report?.let { reportDao.deleteSoundnessReport(it) }
    }

    // --- Clay Lumps Reports ---
    override val clayLumpsReports: Flow<List<ClayLumpsReport>>
        get() = reportDao.getAllClayLumpsReports()

    override fun getClayLumpsReportsForBorehole(boreholeId: String): Flow<List<ClayLumpsReport>> {
        return reportDao.getClayLumpsReportsForBorehole(boreholeId)
    }

    override suspend fun saveClayLumpsReport(report: ClayLumpsReport) {
        reportDao.insertClayLumpsReport(report)
    }

    override suspend fun getClayLumpsReportById(id: String): ClayLumpsReport? {
        return reportDao.getClayLumpsReport(id)
    }

    override suspend fun deleteClayLumpsReport(id: String) {
        val report = reportDao.getClayLumpsReport(id)
        report?.let { reportDao.deleteClayLumpsReport(it) }
    }

    // --- Sand Equivalent Reports ---
    override val sandEquivalentReports: Flow<List<SandEquivalentReport>>
        get() = reportDao.getAllSandEquivalentReports()

    override fun getSandEquivalentReportsForBorehole(boreholeId: String): Flow<List<SandEquivalentReport>> {
        return reportDao.getSandEquivalentReportsForBorehole(boreholeId)
    }

    override suspend fun saveSandEquivalentReport(report: SandEquivalentReport) {
        reportDao.insertSandEquivalentReport(report)
    }

    override suspend fun getSandEquivalentReportById(id: String): SandEquivalentReport? {
        return reportDao.getSandEquivalentReport(id)
    }

    override suspend fun deleteSandEquivalentReport(id: String) {
        val report = reportDao.getSandEquivalentReport(id)
        report?.let { reportDao.deleteSandEquivalentReport(it) }
    }

    // --- Resilient Modulus Reports ---
    override val resilientModulusReports: Flow<List<ResilientModulusReport>>
        get() = reportDao.getAllResilientModulusReports()

    override fun getResilientModulusReportsForBorehole(boreholeId: String): Flow<List<ResilientModulusReport>> {
        return reportDao.getResilientModulusReportsForBorehole(boreholeId)
    }

    override suspend fun saveResilientModulusReport(report: ResilientModulusReport) {
        reportDao.insertResilientModulusReport(report)
    }

    override suspend fun getResilientModulusReportById(id: String): ResilientModulusReport? {
        return reportDao.getResilientModulusReport(id)
    }

    override suspend fun deleteResilientModulusReport(id: String) {
        val report = reportDao.getResilientModulusReport(id)
        report?.let { reportDao.deleteResilientModulusReport(it) }
    }

    // --- (إضافة جديدة) Oversize Correction Reports ---
    override val oversizeCorrectionReports: Flow<List<OversizeCorrectionReport>>
        get() = reportDao.getAllOversizeCorrectionReports()

    override fun getOversizeCorrectionReportsForBorehole(boreholeId: String): Flow<List<OversizeCorrectionReport>> {
        return reportDao.getOversizeCorrectionReportsForBorehole(boreholeId)
    }

    override suspend fun saveOversizeCorrectionReport(report: OversizeCorrectionReport) {
        reportDao.insertOversizeCorrectionReport(report)
    }

    override suspend fun getOversizeCorrectionReportById(id: String): OversizeCorrectionReport? {
        return reportDao.getOversizeCorrectionReport(id)
    }

    override suspend fun deleteOversizeCorrectionReport(id: String) {
        val report = reportDao.getOversizeCorrectionReport(id)
        report?.let { reportDao.deleteOversizeCorrectionReport(it) }
    }


    // --- (إضافة جديدة) Direct Shear (ASTM D3080) ---
    override val directShearReports: Flow<List<DirectShearReport>>
        get() = reportDao.getAllDirectShearReports()

    override fun getDirectShearReportsForBorehole(boreholeId: String): Flow<List<DirectShearReport>> {
        return reportDao.getDirectShearReportsForBorehole(boreholeId)
    }

    override suspend fun saveDirectShearReport(report: DirectShearReport) {
        reportDao.insertDirectShearReport(report)
    }

    override suspend fun getDirectShearReportById(id: String): DirectShearReport? {
        return reportDao.getDirectShearReport(id)
    }

    override suspend fun deleteDirectShearReport(id: String) {
        val report = reportDao.getDirectShearReport(id)
        report?.let { reportDao.deleteDirectShearReport(it) }
    }

    // --- (إضافة جديدة) Unconfined Compression (ASTM D2166) ---
    override val unconfinedTestReports: Flow<List<UnconfinedTestReport>>
        get() = reportDao.getAllUnconfinedTestReports()

    override fun getUnconfinedTestReportsForBorehole(boreholeId: String): Flow<List<UnconfinedTestReport>> {
        return reportDao.getUnconfinedTestReportsForBorehole(boreholeId)
    }

    override suspend fun saveUnconfinedTestReport(report: UnconfinedTestReport) {
        reportDao.insertUnconfinedTestReport(report)
    }

    override suspend fun getUnconfinedTestReportById(id: String): UnconfinedTestReport? {
        return reportDao.getUnconfinedTestReport(id)
    }

    override suspend fun deleteUnconfinedTestReport(id: String) {
        val report = reportDao.getUnconfinedTestReport(id)
        report?.let { reportDao.deleteUnconfinedTestReport(it) }
    }

    // --- (إضافة جديدة) UU Triaxial (ASTM D2850) ---
    override val triaxialTestReports: Flow<List<TriaxialTestReport>>
        get() = reportDao.getAllTriaxialTestReports()

    override fun getTriaxialTestReportsForBorehole(boreholeId: String): Flow<List<TriaxialTestReport>> {
        return reportDao.getTriaxialTestReportsForBorehole(boreholeId)
    }

    override suspend fun saveTriaxialTestReport(report: TriaxialTestReport) {
        reportDao.insertTriaxialTestReport(report)
    }

    override suspend fun getTriaxialTestReportById(id: String): TriaxialTestReport? {
        return reportDao.getTriaxialTestReport(id)
    }

    override suspend fun deleteTriaxialTestReport(id: String) {
        val report = reportDao.getTriaxialTestReport(id)
        report?.let { reportDao.deleteTriaxialTestReport(it) }
    }

    // --- (إضافة جديدة) Consolidation (ASTM D2435) ---
    override val consolidationTestReports: Flow<List<ConsolidationTestReport>>
        get() = reportDao.getAllConsolidationTestReports()

    override fun getConsolidationTestReportsForBorehole(boreholeId: String): Flow<List<ConsolidationTestReport>> {
        return reportDao.getConsolidationTestReportsForBorehole(boreholeId)
    }

    override suspend fun saveConsolidationTestReport(report: ConsolidationTestReport) {
        reportDao.insertConsolidationTestReport(report)
    }

    override suspend fun getConsolidationTestReportById(id: String): ConsolidationTestReport? {
        return reportDao.getConsolidationTestReport(id)
    }

    override suspend fun deleteConsolidationTestReport(id: String) {
        val report = reportDao.getConsolidationTestReport(id)
        report?.let { reportDao.deleteConsolidationTestReport(it) }
    }

    // --- (إضافة جديدة) Hydrometer Reports ---
    override val hydrometerReports: Flow<List<HydrometerReport>>
        get() = reportDao.getAllHydrometerReports()

    override fun getHydrometerReportsForBorehole(boreholeId: String): Flow<List<HydrometerReport>> {
        return reportDao.getHydrometerReportsForBorehole(boreholeId)
    }

    override suspend fun saveHydrometerReport(report: HydrometerReport) {
        reportDao.insertHydrometerReport(report)
    }

    override suspend fun getHydrometerReportById(id: String): HydrometerReport? {
        return reportDao.getHydrometerReportById(id)
    }

    override suspend fun deleteHydrometerReport(id: String) {
        val report = reportDao.getHydrometerReportById(id)
        report?.let { reportDao.deleteHydrometerReport(it) }
    }

    // --- (إضافة جديدة) Permeability Reports ---
    override val permeabilityReports: Flow<List<PermeabilityReport>>
        get() = reportDao.getAllPermeabilityReports()

    override fun getPermeabilityReportsForBorehole(boreholeId: String): Flow<List<PermeabilityReport>> {
        return reportDao.getPermeabilityReportsForBorehole(boreholeId)
    }

    override suspend fun savePermeabilityReport(report: PermeabilityReport) {
        reportDao.insertPermeabilityReport(report)
    }

    override suspend fun getPermeabilityReportById(id: String): PermeabilityReport? {
        return reportDao.getPermeabilityReportById(id)
    }

    override suspend fun deletePermeabilityReport(id: String) {
        val report = reportDao.getPermeabilityReportById(id)
        report?.let { reportDao.deletePermeabilityReport(it) }
    }

    // --- (إضافة جديدة) Dcp Reports ---
    override val dcpReports: Flow<List<DcpReport>>
        get() = reportDao.getAllDcpReports()

    override fun getDcpReportsForBorehole(boreholeId: String): Flow<List<DcpReport>> {
        return reportDao.getDcpReportsForBorehole(boreholeId)
    }

    override suspend fun saveDcpReport(report: DcpReport) {
        reportDao.insertDcpReport(report)
    }

    override suspend fun getDcpReportById(id: String): DcpReport? {
        return reportDao.getDcpReportById(id)
    }

    override suspend fun deleteDcpReport(id: String) {
        val report = reportDao.getDcpReportById(id)
        report?.let { reportDao.deleteDcpReport(it) }
    }

    // --- (إضافة جديدة) MaterialStrength Reports ---
    override val materialStrengthReports: Flow<List<MaterialStrengthReport>>
        get() = reportDao.getAllMaterialStrengthReports()

    override fun getMaterialStrengthReportsForBorehole(boreholeId: String): Flow<List<MaterialStrengthReport>> {
        return reportDao.getMaterialStrengthReportsForBorehole(boreholeId)
    }

    override suspend fun saveMaterialStrengthReport(report: MaterialStrengthReport) {
        reportDao.insertMaterialStrengthReport(report)
    }

    override suspend fun getMaterialStrengthReportById(id: String): MaterialStrengthReport? {
        return reportDao.getMaterialStrengthReportById(id)
    }

    override suspend fun deleteMaterialStrengthReport(id: String) {
        val report = reportDao.getMaterialStrengthReportById(id)
        report?.let { reportDao.deleteMaterialStrengthReport(it) }
    }

    // --- (إضافة جديدة) Fwd Reports ---
    override val fwdReports: Flow<List<FwdReport>>
        get() = reportDao.getAllFwdReports()

    override fun getFwdReportsForProject(projectId: String): Flow<List<FwdReport>> {
        return reportDao.getFwdReportsForProject(projectId)
    }

    override suspend fun saveFwdReport(report: FwdReport) {
        reportDao.insertFwdReport(report)
    }

    override suspend fun getFwdReportById(id: String): FwdReport? {
        return reportDao.getFwdReportById(id)
    }

    override suspend fun deleteFwdReport(id: String) {
        val report = reportDao.getFwdReportById(id)
        report?.let { reportDao.deleteFwdReport(it) }
    }

    // --- (إضافة جديدة) AggregateSg Reports ---
    override val aggregateSgReports: Flow<List<AggregateSgReport>>
        get() = reportDao.getAllAggregateSgReports()

    override fun getAggregateSgReportsForBorehole(boreholeId: String): Flow<List<AggregateSgReport>> {
        return reportDao.getAggregateSgReportsForBorehole(boreholeId)
    }

    override suspend fun saveAggregateSgReport(report: AggregateSgReport) {
        reportDao.insertAggregateSgReport(report)
    }

    override suspend fun getAggregateSgReportById(id: String): AggregateSgReport? {
        return reportDao.getAggregateSgReportById(id)
    }

    override suspend fun deleteAggregateSgReport(id: String) {
        val report = reportDao.getAggregateSgReportById(id)
        report?.let { reportDao.deleteAggregateSgReport(it) }
    }

    // --- (إضافة جديدة) UnitWeight Reports ---
    override val unitWeightReports: Flow<List<UnitWeightReport>>
        get() = reportDao.getAllUnitWeightReports()

    override fun getUnitWeightReportsForBorehole(boreholeId: String): Flow<List<UnitWeightReport>> {
        return reportDao.getUnitWeightReportsForBorehole(boreholeId)
    }

    override suspend fun saveUnitWeightReport(report: UnitWeightReport) {
        reportDao.insertUnitWeightReport(report)
    }

    override suspend fun getUnitWeightReportById(id: String): UnitWeightReport? {
        return reportDao.getUnitWeightReportById(id)
    }

    override suspend fun deleteUnitWeightReport(id: String) {
        val report = reportDao.getUnitWeightReportById(id)
        report?.let { reportDao.deleteUnitWeightReport(it) }
    }
}