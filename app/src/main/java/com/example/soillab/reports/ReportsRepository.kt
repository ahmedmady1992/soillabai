package com.example.soillab.reports.repo

import com.example.soillab.aggquality.*
import com.example.soillab.aggregate.AggregateSgReport
import com.example.soillab.aggregate.UnitWeightReport
import com.example.soillab.cbr.CBRReport
import com.example.soillab.consolidation.ConsolidationTestReport
import com.example.soillab.correction.OversizeCorrectionReport
import com.example.soillab.data.ReportDao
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
import javax.inject.Inject

interface ReportsRepository {
    // دالة واحدة لجلب كل أنواع التقارير أو دوال منفصلة حسب الحاجة
    // هنا سنعرض دوال لكل نوع كما كان في النظام السابق لسهولة الترحيل
    val atterbergReports: Flow<List<AtterbergReport>>
    val cbrReports: Flow<List<CBRReport>>
    val sieveReports: Flow<List<SieveAnalysisReport>>
    val proctorReports: Flow<List<ProctorReport>>
    val specificGravityReports: Flow<List<SpecificGravityReport>>
    val sandConeReports: Flow<List<SandConeReport>>
    val hydrometerReports: Flow<List<HydrometerReport>>
    val permeabilityReports: Flow<List<PermeabilityReport>>
    val dcpReports: Flow<List<DcpReport>>
    val materialStrengthReports: Flow<List<MaterialStrengthReport>>
    val fwdReports: Flow<List<FwdReport>>
    val aggregateSgReports: Flow<List<AggregateSgReport>>
    val unitWeightReports: Flow<List<UnitWeightReport>>
    val laAbrasionReports: Flow<List<LAAbrasionReport>>
    val particleShapeReports: Flow<List<ParticleShapeReport>>
    val soundnessReports: Flow<List<SoundnessReport>>
    val clayLumpsReports: Flow<List<ClayLumpsReport>>
    val sandEquivalentReports: Flow<List<SandEquivalentReport>>
    val resilientModulusReports: Flow<List<ResilientModulusReport>>
    val oversizeCorrectionReports: Flow<List<OversizeCorrectionReport>>
    val directShearReports: Flow<List<DirectShearReport>>
    val unconfinedReports: Flow<List<UnconfinedTestReport>>
    val triaxialReports: Flow<List<TriaxialTestReport>>
    val consolidationReports: Flow<List<ConsolidationTestReport>>
}

class ReportsRepositoryImpl @Inject constructor(
    private val reportDao: ReportDao
) : ReportsRepository {
    override val atterbergReports = reportDao.getAllAtterbergReports()
    override val cbrReports = reportDao.getAllCbrReports()
    override val sieveReports = reportDao.getAllSieveAnalysisReports()
    override val proctorReports = reportDao.getAllProctorReports()
    override val specificGravityReports = reportDao.getAllSpecificGravityReports()
    override val sandConeReports = reportDao.getAllSandConeReports()
    override val hydrometerReports = reportDao.getAllHydrometerReports()
    override val permeabilityReports = reportDao.getAllPermeabilityReports()
    override val dcpReports = reportDao.getAllDcpReports()
    override val materialStrengthReports = reportDao.getAllMaterialStrengthReports()
    override val fwdReports = reportDao.getAllFwdReports()
    override val aggregateSgReports = reportDao.getAllAggregateSgReports()
    override val unitWeightReports = reportDao.getAllUnitWeightReports()
    override val laAbrasionReports = reportDao.getAllLAAbrasionReports()
    override val particleShapeReports = reportDao.getAllParticleShapeReports()
    override val soundnessReports = reportDao.getAllSoundnessReports()
    override val clayLumpsReports = reportDao.getAllClayLumpsReports()
    override val sandEquivalentReports = reportDao.getAllSandEquivalentReports()
    override val resilientModulusReports = reportDao.getAllResilientModulusReports()
    override val oversizeCorrectionReports = reportDao.getAllOversizeCorrectionReports()
    override val directShearReports = reportDao.getAllDirectShearReports()
    override val unconfinedReports = reportDao.getAllUnconfinedTestReports()
    override val triaxialReports = reportDao.getAllTriaxialTestReports()
    override val consolidationReports = reportDao.getAllConsolidationTestReports()
}