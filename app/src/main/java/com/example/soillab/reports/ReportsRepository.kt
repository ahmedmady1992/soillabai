package com.example.soillab.reports

import com.example.soillab.aggquality.*
import com.example.soillab.aggregate.AggregateSgTestWithDetails
import com.example.soillab.aggregate.UnitWeightTestWithDetails
import com.example.soillab.cbr.CbrTestWithDetails
import com.example.soillab.consolidation.ConsolidationTestWithDetails
import com.example.soillab.correction.OversizeCorrectionTestWithDetails
import com.example.soillab.dcp.DcpTestWithDetails
import com.example.soillab.directshear.DirectShearTestWithDetails
import com.example.soillab.triaxial.TriaxialTestWithDetails
import com.example.soillab.unconfined.UnconfinedTestWithDetails
import com.example.soillab.fielddensity.SandConeTest
import com.example.soillab.fwd.FwdTestWithDetails
import com.example.soillab.liquidlimittest.AtterbergTestWithDetails
import com.example.soillab.permeability.PermeabilityTestWithDetails
import com.example.soillab.proctor.ProctorTestWithDetails
import com.example.soillab.resilientmodulus.ResilientModulusTestWithDetails
import com.example.soillab.sieveanalysis.SieveTestWithDetails
import com.example.soillab.specificgravity.SpecificGravityTestWithDetails
import com.example.soillab.strength.MaterialStrengthTestWithDetails
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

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
import com.example.soillab.data.HydrometerTestDetails
import com.example.soillab.data.SandEquivalentDao
import com.example.soillab.data.OversizeCorrectionDao

/**
 * واجهة المستودع لجميع التقارير.
 */
interface ReportsRepository {
    // 1. Classification
    val atterbergReports: Flow<List<AtterbergTestWithDetails>>
    val sieveReports: Flow<List<SieveTestWithDetails>>
    val hydrometerReports: Flow<List<HydrometerTestDetails>>
    val specificGravityReports: Flow<List<SpecificGravityTestWithDetails>>

    // 2. Compaction & Density
    val proctorReports: Flow<List<ProctorTestWithDetails>>
    val sandConeReports: Flow<List<SandConeTest>>
    val cbrReports: Flow<List<CbrTestWithDetails>>
    val dcpReports: Flow<List<DcpTestWithDetails>>

    // 3. Strength & Geotech
    val directShearReports: Flow<List<DirectShearTestWithDetails>>
    val unconfinedReports: Flow<List<UnconfinedTestWithDetails>>
    val triaxialReports: Flow<List<TriaxialTestWithDetails>>
    val consolidationReports: Flow<List<ConsolidationTestWithDetails>>
    val permeabilityReports: Flow<List<PermeabilityTestWithDetails>>
    val materialStrengthReports: Flow<List<MaterialStrengthTestWithDetails>>
    val resilientModulusReports: Flow<List<ResilientModulusTestWithDetails>>
    val fwdReports: Flow<List<FwdTestWithDetails>>

    // 4. Aggregate & Asphalt
    val aggregateSgReports: Flow<List<AggregateSgTestWithDetails>>
    val unitWeightReports: Flow<List<UnitWeightTestWithDetails>>
    val laAbrasionReports: Flow<List<LaAbrasionTest>>
    val particleShapeReports: Flow<List<ParticleShapeTest>>
    val soundnessReports: Flow<List<SoundnessTestWithDetails>>
    val clayLumpsReports: Flow<List<ClayLumpsTest>>
    val sandEquivalentReports: Flow<List<SandEquivalentTestWithDetails>>
    val oversizeCorrectionReports: Flow<List<OversizeCorrectionTestWithDetails>>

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

    override val atterbergReports: Flow<List<AtterbergTestWithDetails>> = atterbergDao.getAllAtterbergTestsWithDetails()
    override val sieveReports: Flow<List<SieveTestWithDetails>> = sieveDao.getAllSieveTestsWithDetails()
    override val hydrometerReports: Flow<List<HydrometerTestDetails>> = hydrometerDao.getAllHydrometerTestsWithDetails()
    override val specificGravityReports: Flow<List<SpecificGravityTestWithDetails>> = specificGravityDao.getAllSpecificGravityTestsWithDetails()

    override val proctorReports: Flow<List<ProctorTestWithDetails>> = proctorDao.getAllProctorTestsWithDetails()
    override val sandConeReports: Flow<List<SandConeTest>> = sandConeDao.getAllSandConeTests()
    override val cbrReports: Flow<List<CbrTestWithDetails>> = cbrDao.getAllCbrTestsWithDetails()
    override val dcpReports: Flow<List<DcpTestWithDetails>> = dcpDao.getAllDcpTestsWithDetails()

    override val directShearReports: Flow<List<DirectShearTestWithDetails>> = directShearDao.getAllDirectShearTestsWithDetails()
    override val unconfinedReports: Flow<List<UnconfinedTestWithDetails>> = unconfinedTestDao.getAllUnconfinedTestsWithDetails()
    override val triaxialReports: Flow<List<TriaxialTestWithDetails>> = triaxialTestDao.getAllTriaxialTestsWithDetails()
    override val consolidationReports: Flow<List<ConsolidationTestWithDetails>> = consolidationTestDao.getAllConsolidationTestsWithDetails()
    override val permeabilityReports: Flow<List<PermeabilityTestWithDetails>> = permeabilityDao.getAllPermeabilityTestsWithDetails()
    override val materialStrengthReports: Flow<List<MaterialStrengthTestWithDetails>> = materialStrengthDao.getAllMaterialStrengthTestsWithDetails()
    override val resilientModulusReports: Flow<List<ResilientModulusTestWithDetails>> = resilientModulusDao.getAllResilientModulusTestsWithDetails()
    override val fwdReports: Flow<List<FwdTestWithDetails>> = fwdDao.getAllFwdTestsWithDetails()

    override val aggregateSgReports: Flow<List<AggregateSgTestWithDetails>> = aggregateReportDao.getAllAggregateSgTestsWithDetails()
    override val unitWeightReports: Flow<List<UnitWeightTestWithDetails>> = aggregateReportDao.getAllUnitWeightTestsWithDetails()
    override val laAbrasionReports: Flow<List<LaAbrasionTest>> = laAbrasionDao.getAllLaAbrasionTestsWithDetails()
    override val particleShapeReports: Flow<List<ParticleShapeTest>> = particleShapeDao.getAllParticleShapeTestsWithDetails()
    override val soundnessReports: Flow<List<SoundnessTestWithDetails>> = soundnessDao.getAllSoundnessTestsWithDetails()
    override val clayLumpsReports: Flow<List<ClayLumpsTest>> = clayLumpsDao.getAllClayLumpsTestsWithDetails()
    override val sandEquivalentReports: Flow<List<SandEquivalentTestWithDetails>> = sandEquivalentDao.getAllSandEquivalentTestsWithDetails()
    override val oversizeCorrectionReports: Flow<List<OversizeCorrectionTestWithDetails>> = oversizeCorrectionDao.getAllOversizeCorrectionTestsWithDetails()

    override suspend fun deleteAtterbergReport(id: String) { atterbergDao.deleteTestById(id) }
    override suspend fun deleteSieveReport(id: String) { sieveDao.deleteTestById(id) }
    override suspend fun deleteHydrometerReport(id: String) { hydrometerDao.deleteTestById(id) }
    override suspend fun deleteSpecificGravityReport(id: String) { specificGravityDao.deleteTestById(id) }
    override suspend fun deleteProctorReport(id: String) { proctorDao.deleteTestById(id) }
    override suspend fun deleteSandConeReport(id: String) { sandConeDao.deleteTestById(id) }
    override suspend fun deleteCbrReport(id: String) { cbrDao.deleteTestById(id) }
    override suspend fun deleteDcpReport(id: String) { dcpDao.deleteTestById(id) }
    override suspend fun deleteDirectShearReport(id: String) { directShearDao.deleteTestById(id) }
    override suspend fun deleteUnconfinedReport(id: String) { unconfinedTestDao.deleteTestById(id) }
    override suspend fun deleteTriaxialReport(id: String) { triaxialTestDao.deleteTestById(id) }
    override suspend fun deleteConsolidationReport(id: String) { consolidationTestDao.deleteTestById(id) }
    override suspend fun deletePermeabilityReport(id: String) { permeabilityDao.deleteTestById(id) }
    override suspend fun deleteMaterialStrengthReport(id: String) { materialStrengthDao.deleteTestById(id) }
    override suspend fun deleteResilientModulusReport(id: String) { resilientModulusDao.deleteTestById(id) }
    override suspend fun deleteFwdReport(id: String) { fwdDao.deleteTestById(id) }
    override suspend fun deleteAggregateSgReport(id: String) { aggregateReportDao.deleteAggregateSgTestById(id) }
    override suspend fun deleteUnitWeightReport(id: String) { aggregateReportDao.deleteUnitWeightTestById(id) }
    override suspend fun deleteLaAbrasionReport(id: String) { laAbrasionDao.deleteTestById(id) }
    override suspend fun deleteParticleShapeReport(id: String) { particleShapeDao.deleteTestById(id) }
    override suspend fun deleteSoundnessReport(id: String) { soundnessDao.deleteTestById(id) }
    override suspend fun deleteClayLumpsReport(id: String) { clayLumpsDao.deleteTestById(id) }
    override suspend fun deleteSandEquivalentReport(id: String) { sandEquivalentDao.deleteTestById(id) }
    override suspend fun deleteOversizeCorrectionReport(id: String) { oversizeCorrectionDao.deleteTestById(id) }
}
