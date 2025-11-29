package com.example.soillab.reports

import com.example.soillab.aggquality.*
import com.example.soillab.aggregate.AggregateSgReport
import com.example.soillab.aggregate.UnitWeightReport
import com.example.soillab.cbr.CBRReport
import com.example.soillab.consolidation.ConsolidationTestReport
import com.example.soillab.correction.OversizeCorrectionReport
import com.example.soillab.data.ReportDao
import com.example.soillab.dcp.DcpReport
import com.example.soillab.directshear.DirectShearReport
// Corrected import for TriaxialTestReport
import com.example.soillab.triaxial.TriaxialTestReport
// Corrected import for UnconfinedTestReport
import com.example.soillab.unconfined.UnconfinedTestReport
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

/**
 * واجهة المستودع لجميع التقارير.
 */
interface ReportsRepository {
    // 1. Classification
    val atterbergReports: Flow<List<AtterbergReport>>
    val sieveReports: Flow<List<SieveAnalysisReport>>
    val hydrometerReports: Flow<List<HydrometerReport>>
    val specificGravityReports: Flow<List<SpecificGravityReport>>

    // 2. Compaction & Density
    val proctorReports: Flow<List<ProctorReport>>
    val sandConeReports: Flow<List<SandConeReport>>
    val cbrReports: Flow<List<CBRReport>>
    val dcpReports: Flow<List<DcpReport>>

    // 3. Strength & Geotech
    val directShearReports: Flow<List<DirectShearReport>>
    val unconfinedReports: Flow<List<UnconfinedTestReport>>
    val triaxialReports: Flow<List<TriaxialTestReport>>
    val consolidationReports: Flow<List<ConsolidationTestReport>>
    val permeabilityReports: Flow<List<PermeabilityReport>>
    val materialStrengthReports: Flow<List<MaterialStrengthReport>>
    val resilientModulusReports: Flow<List<ResilientModulusReport>>
    val fwdReports: Flow<List<FwdReport>>

    // 4. Aggregate & Asphalt
    val aggregateSgReports: Flow<List<AggregateSgReport>>
    val unitWeightReports: Flow<List<UnitWeightReport>>
    val laAbrasionReports: Flow<List<LAAbrasionReport>>
    val particleShapeReports: Flow<List<ParticleShapeReport>>
    val soundnessReports: Flow<List<SoundnessReport>>
    val clayLumpsReports: Flow<List<ClayLumpsReport>>
    val sandEquivalentReports: Flow<List<SandEquivalentReport>>
    val oversizeCorrectionReports: Flow<List<OversizeCorrectionReport>>

    // Delete Methods
    suspend fun deleteAtterbergReport(id: String)
    suspend fun deleteSieveReport(id: String)
    suspend fun deleteHydrometerReport(id: String)
    suspend fun deleteSpecificGravityReport(id: String)
    suspend fun deleteProctorReport(id: String)
    suspend fun deleteSandConeReport(id: String)
    suspend fun deleteCbrReport(id: String)
    suspend fun deleteDcpReport(id: String)
    suspend fun deleteDirectShearReport(id: String)
    suspend fun deleteUnconfinedReport(id: String)
    suspend fun deleteTriaxialReport(id: String)
    suspend fun deleteConsolidationReport(id: String)
    suspend fun deletePermeabilityReport(id: String)
    suspend fun deleteMaterialStrengthReport(id: String)
    suspend fun deleteResilientModulusReport(id: String)
    suspend fun deleteFwdReport(id: String)
    suspend fun deleteAggregateSgReport(id: String)
    suspend fun deleteUnitWeightReport(id: String)
    suspend fun deleteLaAbrasionReport(id: String)
    suspend fun deleteParticleShapeReport(id: String)
    suspend fun deleteSoundnessReport(id: String)
    suspend fun deleteClayLumpsReport(id: String)
    suspend fun deleteSandEquivalentReport(id: String)
    suspend fun deleteOversizeCorrectionReport(id: String)
}

/**
 * التنفيذ الفعلي (Implementation).
 * تم تصحيح استدعاءات DAO لتطابق الأسماء الموجودة في ReportDao بدقة.
 */
class ReportsRepositoryImpl @Inject constructor(
    private val reportDao: ReportDao
) : ReportsRepository {

    // --- Flows ---
    override val atterbergReports = reportDao.getAllAtterbergReports()
    override val sieveReports = reportDao.getAllSieveAnalysisReports()
    override val hydrometerReports = reportDao.getAllHydrometerReports()
    override val specificGravityReports = reportDao.getAllSpecificGravityReports()

    override val proctorReports = reportDao.getAllProctorReports()
    override val sandConeReports = reportDao.getAllSandConeReports()
    override val cbrReports = reportDao.getAllCbrReports()
    override val dcpReports = reportDao.getAllDcpReports()

    override val directShearReports = reportDao.getAllDirectShearReports()
    override val unconfinedReports = reportDao.getAllUnconfinedTestReports()
    override val triaxialReports = reportDao.getAllTriaxialTestReports()
    override val consolidationReports = reportDao.getAllConsolidationTestReports()
    override val permeabilityReports = reportDao.getAllPermeabilityReports()
    override val materialStrengthReports = reportDao.getAllMaterialStrengthReports()
    override val resilientModulusReports = reportDao.getAllResilientModulusReports()
    override val fwdReports = reportDao.getAllFwdReports()

    override val aggregateSgReports = reportDao.getAllAggregateSgReports()
    override val unitWeightReports = reportDao.getAllUnitWeightReports()
    override val laAbrasionReports = reportDao.getAllLAAbrasionReports()
    override val particleShapeReports = reportDao.getAllParticleShapeReports()
    override val soundnessReports = reportDao.getAllSoundnessReports()
    override val clayLumpsReports = reportDao.getAllClayLumpsReports()
    override val sandEquivalentReports = reportDao.getAllSandEquivalentReports()
    override val oversizeCorrectionReports = reportDao.getAllOversizeCorrectionReports()

    // --- Delete Implementations ---
    // تم استخدام النمط: جلب التقرير ثم حذفه (كما طلبت) مع تصحيح اسم دالة الجلب (ById عند الضرورة)

    override suspend fun deleteAtterbergReport(id: String) {
        reportDao.getAtterbergReport(id)?.let { reportDao.deleteAtterbergReport(it) }
    }

    override suspend fun deleteSieveReport(id: String) {
        // Sieve يستخدم ById في الـ Dao
        reportDao.getSieveAnalysisReportById(id)?.let { reportDao.deleteSieveAnalysisReport(it) }
    }

    override suspend fun deleteHydrometerReport(id: String) {
        // Hydrometer يستخدم ById في الـ Dao
        reportDao.getHydrometerReportById(id)?.let { reportDao.deleteHydrometerReport(it) }
    }

    override suspend fun deleteSpecificGravityReport(id: String) {
        reportDao.getSpecificGravityReport(id)?.let { reportDao.deleteSpecificGravityReport(it) }
    }

    override suspend fun deleteProctorReport(id: String) {
        reportDao.getProctorReport(id)?.let { reportDao.deleteProctorReport(it) }
    }

    override suspend fun deleteSandConeReport(id: String) {
        reportDao.getSandConeReport(id)?.let { reportDao.deleteSandConeReport(it) }
    }

    override suspend fun deleteCbrReport(id: String) {
        reportDao.getCbrReport(id)?.let { reportDao.deleteCbrReport(it) }
    }

    override suspend fun deleteDcpReport(id: String) {
        // DCP يستخدم ById
        reportDao.getDcpReportById(id)?.let { reportDao.deleteDcpReport(it) }
    }

    override suspend fun deleteDirectShearReport(id: String) {
        reportDao.getDirectShearReport(id)?.let { reportDao.deleteDirectShearReport(it) }
    }

    override suspend fun deleteUnconfinedReport(id: String) {
        reportDao.getUnconfinedTestReport(id)?.let { reportDao.deleteUnconfinedTestReport(it) }
    }

    override suspend fun deleteTriaxialReport(id: String) {
        reportDao.getTriaxialTestReport(id)?.let { reportDao.deleteTriaxialTestReport(it) }
    }

    override suspend fun deleteConsolidationReport(id: String) {
        reportDao.getConsolidationTestReport(id)?.let { reportDao.deleteConsolidationTestReport(it) }
    }

    override suspend fun deletePermeabilityReport(id: String) {
        // Permeability يستخدم ById
        reportDao.getPermeabilityReportById(id)?.let { reportDao.deletePermeabilityReport(it) }
    }

    override suspend fun deleteMaterialStrengthReport(id: String) {
        // MaterialStrength يستخدم ById
        reportDao.getMaterialStrengthReportById(id)?.let { reportDao.deleteMaterialStrengthReport(it) }
    }

    override suspend fun deleteResilientModulusReport(id: String) {
        reportDao.getResilientModulusReport(id)?.let { reportDao.deleteResilientModulusReport(it) }
    }

    override suspend fun deleteFwdReport(id: String) {
        // FWD يستخدم ById
        reportDao.getFwdReportById(id)?.let { reportDao.deleteFwdReport(it) }
    }

    override suspend fun deleteAggregateSgReport(id: String) {
        // AggSG يستخدم ById
        reportDao.getAggregateSgReportById(id)?.let { reportDao.deleteAggregateSgReport(it) }
    }

    override suspend fun deleteUnitWeightReport(id: String) {
        // UnitWeight يستخدم ById
        reportDao.getUnitWeightReportById(id)?.let { reportDao.deleteUnitWeightReport(it) }
    }

    override suspend fun deleteLaAbrasionReport(id: String) {
        reportDao.getLAAbrasionReport(id)?.let { reportDao.deleteLAAbrasionReport(it) }
    }

    override suspend fun deleteParticleShapeReport(id: String) {
        reportDao.getParticleShapeReport(id)?.let { reportDao.deleteParticleShapeReport(it) }
    }

    override suspend fun deleteSoundnessReport(id: String) {
        reportDao.getSoundnessReport(id)?.let { reportDao.deleteSoundnessReport(it) }
    }

    override suspend fun deleteClayLumpsReport(id: String) {
        reportDao.getClayLumpsReport(id)?.let { reportDao.deleteClayLumpsReport(it) }
    }

    override suspend fun deleteSandEquivalentReport(id: String) {
        reportDao.getSandEquivalentReport(id)?.let { reportDao.deleteSandEquivalentReport(it) }
    }

    override suspend fun deleteOversizeCorrectionReport(id: String) {
        reportDao.getOversizeCorrectionReport(id)?.let { reportDao.deleteOversizeCorrectionReport(it) }
    }
}