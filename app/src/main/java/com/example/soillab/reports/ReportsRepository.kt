package com.example.soillab.reports

import com.example.soillab.aggquality.*
import com.example.soillab.aggregate.AggregateSgReport
import com.example.soillab.aggregate.UnitWeightReport
import com.example.soillab.cbr.CBRReport
import com.example.soillab.consolidation.ConsolidationTestReport
import com.example.soillab.correction.OversizeCorrectionReport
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

// Add imports for specific DAOs
import com.example.soillab.data.AtterbergDao
import com.example.soillab.data.HydrometerDao
import com.example.soillab.data.SieveDao
import com.example.soillab.data.SpecificGravityDao
import com.example.soillab.data.ProctorDao
import com.example.soillab.data.SandConeDao
import com.example.soillab.data.CbrDao
import com.example.soillab.data.DcpDao
import com.example.soillab.data.DirectShearDao
import com.example.soillab.data.UnconfinedTestDao
import com.example.soillab.data.TriaxialTestDao
import com.example.soillab.data.ConsolidationTestDao
import com.example.soillab.data.PermeabilityDao
import com.example.soillab.data.MaterialStrengthDao
import com.example.soillab.data.ResilientModulusDao
import com.example.soillab.data.FwdDao
import com.example.soillab.data.AggregateReportDao
import com.example.soillab.data.LaAbrasionDao
import com.example.soillab.data.ParticleShapeDao
import com.example.soillab.data.SoundnessDao
import com.example.soillab.data.ClayLumpsDao
import com.example.soillab.data.SandEquivalentDao
import com.example.soillab.data.OversizeCorrectionDao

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
    private val atterbergDao: AtterbergDao,
    private val sieveDao: SieveDao,
    private val hydrometerDao: HydrometerDao,
    private val specificGravityDao: SpecificGravityDao,
    private val proctorDao: ProctorDao,
    private val sandConeDao: SandConeDao,
    private val cbrDao: CbrDao,
    private val dcpDao: DcpDao,
    private val directShearDao: DirectShearDao,
    private val unconfinedTestDao: UnconfinedTestDao,
    private val triaxialTestDao: TriaxialTestDao,
    private val consolidationTestDao: ConsolidationTestDao,
    private val permeabilityDao: PermeabilityDao,
    private val materialStrengthDao: MaterialStrengthDao,
    private val resilientModulusDao: ResilientModulusDao,
    private val fwdDao: FwdDao,
    private val aggregateReportDao: AggregateReportDao,
    private val laAbrasionDao: LaAbrasionDao,
    private val particleShapeDao: ParticleShapeDao,
    private val soundnessDao: SoundnessDao,
    private val clayLumpsDao: ClayLumpsDao,
    private val sandEquivalentDao: SandEquivalentDao,
    private val oversizeCorrectionDao: OversizeCorrectionDao
) : ReportsRepository {

    // --- Flows ---
    override val atterbergReports: Flow<List<AtterbergReport>> = atterbergDao.getAllAtterbergReports()
    override val sieveReports: Flow<List<SieveAnalysisReport>> = sieveDao.getAllSieveAnalysisReports()
    override val hydrometerReports: Flow<List<HydrometerReport>> = hydrometerDao.getAllHydrometerReports()
    override val specificGravityReports: Flow<List<SpecificGravityReport>> = specificGravityDao.getAllSpecificGravityReports()

    override val proctorReports: Flow<List<ProctorReport>> = proctorDao.getAllProctorReports()
    override val sandConeReports: Flow<List<SandConeReport>> = sandConeDao.getAllSandConeReports()
    override val cbrReports: Flow<List<CBRReport>> = cbrDao.getAllCbrReports()
    override val dcpReports: Flow<List<DcpReport>> = dcpDao.getAllDcpReports()

    override val directShearReports: Flow<List<DirectShearReport>> = directShearDao.getAllDirectShearReports()
    override val unconfinedReports: Flow<List<UnconfinedTestReport>> = unconfinedTestDao.getAllUnconfinedTestReports()
    override val triaxialReports: Flow<List<TriaxialTestReport>> = triaxialTestDao.getAllTriaxialTestReports()
    override val consolidationReports: Flow<List<ConsolidationTestReport>> = consolidationTestDao.getAllConsolidationTestReports()
    override val permeabilityReports: Flow<List<PermeabilityReport>> = permeabilityDao.getAllPermeabilityReports()
    override val materialStrengthReports: Flow<List<MaterialStrengthReport>> = materialStrengthDao.getAllMaterialStrengthReports()
    override val resilientModulusReports: Flow<List<ResilientModulusReport>> = resilientModulusDao.getAllResilientModulusReports()
    override val fwdReports: Flow<List<FwdReport>> = fwdDao.getAllFwdReports()

    override val aggregateSgReports: Flow<List<AggregateSgReport>> = aggregateReportDao.getAllAggregateSgReports()
    override val unitWeightReports: Flow<List<UnitWeightReport>> = aggregateReportDao.getAllUnitWeightReports()
    override val laAbrasionReports: Flow<List<LAAbrasionReport>> = laAbrasionDao.getAllLAAbrasionReports()
    override val particleShapeReports: Flow<List<ParticleShapeReport>> = particleShapeDao.getAllParticleShapeReports()
    override val soundnessReports: Flow<List<SoundnessReport>> = soundnessDao.getAllSoundnessReports()
    override val clayLumpsReports: Flow<List<ClayLumpsReport>> = clayLumpsDao.getAllClayLumpsReports()
    override val sandEquivalentReports: Flow<List<SandEquivalentReport>> = sandEquivalentDao.getAllSandEquivalentReports()
    override val oversizeCorrectionReports: Flow<List<OversizeCorrectionReport>> = oversizeCorrectionDao.getAllOversizeCorrectionReports()

    // --- Delete Implementations ---
    // تم استخدام النمط: جلب التقرير ثم حذفه (كما طلبت) مع تصحيح اسم دالة الجلب (ById عند الضرورة)

    override suspend fun deleteAtterbergReport(id: String) {
        atterbergDao.getAtterbergReport(id)?.let { atterbergDao.deleteAtterbergReport(it) }
    }

    override suspend fun deleteSieveReport(id: String) {
        // Sieve يستخدم ById في الـ Dao
        sieveDao.getSieveAnalysisReportById(id)?.let { sieveDao.deleteSieveAnalysisReport(it) }
    }

    override suspend fun deleteHydrometerReport(id: String) {
        // Hydrometer يستخدم ById في الـ Dao
        hydrometerDao.getHydrometerReportById(id)?.let { hydrometerDao.deleteHydrometerReport(it) }
    }

    override suspend fun deleteSpecificGravityReport(id: String) {
        specificGravityDao.getSpecificGravityReport(id)?.let { specificGravityDao.deleteSpecificGravityReport(it) }
    }

    override suspend fun deleteProctorReport(id: String) {
        proctorDao.getProctorReport(id)?.let { proctorDao.deleteProctorReport(it) }
    }

    override suspend fun deleteSandConeReport(id: String) {
        sandConeDao.getSandConeReport(id)?.let { sandConeDao.deleteSandConeReport(it) }
    }

    override suspend fun deleteCbrReport(id: String) {
        cbrDao.getCbrReport(id)?.let { cbrDao.deleteCbrReport(it) }
    }

    override suspend fun deleteDcpReport(id: String) {
        // DCP يستخدم ById
        dcpDao.getDcpReportById(id)?.let { dcpDao.deleteDcpReport(it) }
    }

    override suspend fun deleteDirectShearReport(id: String) {
        directShearDao.getDirectShearReport(id)?.let { directShearDao.deleteDirectShearReport(it) }
    }

    override suspend fun deleteUnconfinedReport(id: String) {
        unconfinedTestDao.getUnconfinedTestReport(id)?.let { unconfinedTestDao.deleteUnconfinedTestReport(it) }
    }

    override suspend fun deleteTriaxialReport(id: String) {
        triaxialTestDao.getTriaxialTestReport(id)?.let { triaxialTestDao.deleteTriaxialTestReport(it) }
    }

    override suspend fun deleteConsolidationReport(id: String) {
        consolidationTestDao.getConsolidationTestReport(id)?.let { consolidationTestDao.deleteConsolidationTestReport(it) }
    }

    override suspend fun deletePermeabilityReport(id: String) {
        // Permeability يستخدم ById
        permeabilityDao.getPermeabilityReportById(id)?.let { permeabilityDao.deletePermeabilityReport(it) }
    }

    override suspend fun deleteMaterialStrengthReport(id: String) {
        // MaterialStrength يستخدم ById
        materialStrengthDao.getMaterialStrengthReportById(id)?.let { materialStrengthDao.deleteMaterialStrengthReport(it) }
    }

    override suspend fun deleteResilientModulusReport(id: String) {
        resilientModulusDao.getResilientModulusReport(id)?.let { resilientModulusDao.deleteResilientModulusReport(it) }
    }

    override suspend fun deleteFwdReport(id: String) {
        fwdDao.getFwdReportById(id)?.let { fwdDao.deleteFwdReport(it) }
    }

    override suspend fun deleteAggregateSgReport(id: String) {
        aggregateReportDao.getAggregateSgReportById(id)?.let { aggregateReportDao.deleteAggregateSgReport(it) }
    }

    override suspend fun deleteUnitWeightReport(id: String) {
        aggregateReportDao.getUnitWeightReportById(id)?.let { aggregateReportDao.deleteUnitWeightReport(it) }
    }

    override suspend fun deleteLaAbrasionReport(id: String) {
        laAbrasionDao.getLAAbrasionReport(id)?.let { laAbrasionDao.deleteLAAbrasionReport(it) }
    }

    override suspend fun deleteParticleShapeReport(id: String) {
        particleShapeDao.getParticleShapeReport(id)?.let { particleShapeDao.deleteParticleShapeReport(it) }
    }

    override suspend fun deleteSoundnessReport(id: String) {
        soundnessDao.getSoundnessReport(id)?.let { soundnessDao.deleteSoundnessReport(it) }
    }

    override suspend fun deleteClayLumpsReport(id: String) {
        clayLumpsDao.getClayLumpsReport(id)?.let { clayLumpsDao.deleteClayLumpsReport(it) }
    }

    override suspend fun deleteSandEquivalentReport(id: String) {
        sandEquivalentDao.getSandEquivalentReport(id)?.let { sandEquivalentDao.deleteSandEquivalentReport(it) }
    }

    override suspend fun deleteOversizeCorrectionReport(id: String) {
        oversizeCorrectionDao.getOversizeCorrectionReport(id)?.let { oversizeCorrectionDao.deleteOversizeCorrectionReport(it) }
    }
}