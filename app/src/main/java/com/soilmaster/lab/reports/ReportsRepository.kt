package com.soilmaster.lab.reports

import com.soilmaster.lab.aggquality.*
import com.soilmaster.lab.aggregate.AggregateSgTestWithDetails
import com.soilmaster.lab.aggregate.UnitWeightTestWithDetails
import com.soilmaster.lab.cbr.CbrTestWithDetails
import com.soilmaster.lab.consolidation.ConsolidationTestWithDetails
import com.soilmaster.lab.correction.OversizeCorrectionTestWithDetails
import com.soilmaster.lab.dcp.DcpTestWithDetails
import com.soilmaster.lab.directshear.DirectShearTestWithDetails
import com.soilmaster.lab.triaxial.TriaxialTestWithDetails
import com.soilmaster.lab.unconfined.UnconfinedTestWithDetails
import com.soilmaster.lab.fielddensity.SandConeTest
import com.soilmaster.lab.fwd.FwdTestWithDetails
import com.soilmaster.lab.liquidlimittest.AtterbergTestWithDetails
import com.soilmaster.lab.permeability.PermeabilityTestWithDetails
import com.soilmaster.lab.proctor.ProctorTestWithDetails
import com.soilmaster.lab.resilientmodulus.ResilientModulusTestWithDetails
import com.soilmaster.lab.sieveanalysis.SieveTestWithDetails
import com.soilmaster.lab.specificgravity.SpecificGravityTestWithDetails
import com.soilmaster.lab.strength.MaterialStrengthTestWithDetails
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

import com.soilmaster.lab.data.AtterbergDao
import com.soilmaster.lab.data.HydrometerDao
import com.soilmaster.lab.data.SieveDao
import com.soilmaster.lab.data.SpecificGravityDao
import com.soilmaster.lab.data.ProctorDao
import com.soilmaster.lab.data.SandConeDao
import com.soilmaster.lab.data.CbrDao
import com.soilmaster.lab.data.DcpDao
import com.soilmaster.lab.data.DirectShearDao
import com.soilmaster.lab.data.UnconfinedTestDao
import com.soilmaster.lab.data.TriaxialTestDao
import com.soilmaster.lab.data.ConsolidationTestDao
import com.soilmaster.lab.data.PermeabilityDao
import com.soilmaster.lab.data.MaterialStrengthDao
import com.soilmaster.lab.data.ResilientModulusDao
import com.soilmaster.lab.data.FwdDao
import com.soilmaster.lab.data.AggregateReportDao
import com.soilmaster.lab.data.LaAbrasionDao
import com.soilmaster.lab.data.ParticleShapeDao
import com.soilmaster.lab.data.SoundnessDao
import com.soilmaster.lab.data.ClayLumpsDao
import com.soilmaster.lab.data.HydrometerTestDetails
import com.soilmaster.lab.data.SandEquivalentDao
import com.soilmaster.lab.data.OversizeCorrectionDao

/**
 * واجهة المستودع لجميع التقارير.
 */
interface ReportsRepository {
    // 1. Classification
    fun getAtterbergReports(userId: String): Flow<List<AtterbergTestWithDetails>>
    fun getSieveReports(userId: String): Flow<List<SieveTestWithDetails>>
    fun getHydrometerReports(userId: String): Flow<List<HydrometerTestDetails>>
    fun getSpecificGravityReports(userId: String): Flow<List<SpecificGravityTestWithDetails>>

    // 2. Compaction & Density
    fun getProctorReports(userId: String): Flow<List<ProctorTestWithDetails>>
    fun getSandConeReports(userId: String): Flow<List<SandConeTest>>
    fun getCbrReports(userId: String): Flow<List<CbrTestWithDetails>>
    fun getDcpReports(userId: String): Flow<List<DcpTestWithDetails>>

    // 3. Strength & Geotech
    fun getDirectShearReports(userId: String): Flow<List<DirectShearTestWithDetails>>
    fun getUnconfinedReports(userId: String): Flow<List<UnconfinedTestWithDetails>>
    fun getTriaxialReports(userId: String): Flow<List<TriaxialTestWithDetails>>
    fun getConsolidationReports(userId: String): Flow<List<ConsolidationTestWithDetails>>
    fun getPermeabilityReports(userId: String): Flow<List<PermeabilityTestWithDetails>>
    fun getMaterialStrengthReports(userId: String): Flow<List<MaterialStrengthTestWithDetails>>
    fun getResilientModulusReports(userId: String): Flow<List<ResilientModulusTestWithDetails>>
    fun getFwdReports(userId: String): Flow<List<FwdTestWithDetails>>

    // 4. Aggregate & Asphalt
    fun getAggregateSgReports(userId: String): Flow<List<AggregateSgTestWithDetails>>
    fun getUnitWeightReports(userId: String): Flow<List<UnitWeightTestWithDetails>>
    fun getLaAbrasionReports(userId: String): Flow<List<LaAbrasionTest>>
    fun getParticleShapeReports(userId: String): Flow<List<ParticleShapeTest>>
    fun getSoundnessReports(userId: String): Flow<List<SoundnessTestWithDetails>>
    fun getClayLumpsReports(userId: String): Flow<List<ClayLumpsTestWithDetails>>
    fun getSandEquivalentReports(userId: String): Flow<List<SandEquivalentTestWithDetails>>
    fun getOversizeCorrectionReports(userId: String): Flow<List<OversizeCorrectionTestWithDetails>>

    // Delete Methods
    suspend fun deleteAtterbergReport(id: String, userId: String)
    suspend fun deleteSieveReport(id: String, userId: String)
    suspend fun deleteHydrometerReport(id: String, userId: String)
    suspend fun deleteSpecificGravityReport(id: String, userId: String)
    suspend fun deleteProctorReport(id: String, userId: String)
    suspend fun deleteSandConeReport(id: String, userId: String)
    suspend fun deleteCbrReport(id: String, userId: String)
    suspend fun deleteDcpReport(id: String, userId: String)
    suspend fun deleteDirectShearReport(id: String, userId: String)
    suspend fun deleteUnconfinedReport(id: String, userId: String)
    suspend fun deleteTriaxialReport(id: String, userId: String)
    suspend fun deleteConsolidationReport(id: String, userId: String)
    suspend fun deletePermeabilityReport(id: String, userId: String)
    suspend fun deleteMaterialStrengthReport(id: String, userId: String)
    suspend fun deleteResilientModulusReport(id: String, userId: String)
    suspend fun deleteFwdReport(id: String, userId: String)
    suspend fun deleteAggregateSgReport(id: String, userId: String)
    suspend fun deleteUnitWeightReport(id: String, userId: String)
    suspend fun deleteLaAbrasionReport(id: String, userId: String)
    suspend fun deleteParticleShapeReport(id: String, userId: String)
    suspend fun deleteSoundnessReport(id: String, userId: String)
    suspend fun deleteClayLumpsReport(id: String, userId: String)
    suspend fun deleteSandEquivalentReport(id: String, userId: String)
    suspend fun deleteOversizeCorrectionReport(id: String, userId: String)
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

    override fun getAtterbergReports(userId: String): Flow<List<AtterbergTestWithDetails>> = atterbergDao.getAllAtterbergTestsWithDetails(userId)
    override fun getSieveReports(userId: String): Flow<List<SieveTestWithDetails>> = sieveDao.getAllSieveTestsWithDetails(userId)
    override fun getHydrometerReports(userId: String): Flow<List<HydrometerTestDetails>> = hydrometerDao.getAllHydrometerTestsWithDetails(userId)
    override fun getSpecificGravityReports(userId: String): Flow<List<SpecificGravityTestWithDetails>> = specificGravityDao.getAllSpecificGravityTestsWithDetails(userId)

    override fun getProctorReports(userId: String): Flow<List<ProctorTestWithDetails>> = proctorDao.getAllProctorTestsWithDetails(userId)
    override fun getSandConeReports(userId: String): Flow<List<SandConeTest>> = sandConeDao.getAllSandConeTests(userId)
    override fun getCbrReports(userId: String): Flow<List<CbrTestWithDetails>> = cbrDao.getAllCbrTestsWithDetails(userId)
    override fun getDcpReports(userId: String): Flow<List<DcpTestWithDetails>> = dcpDao.getAllDcpTestsWithDetails(userId)

    override fun getDirectShearReports(userId: String): Flow<List<DirectShearTestWithDetails>> = directShearDao.getAllDirectShearTestsWithDetails(userId)
    override fun getUnconfinedReports(userId: String): Flow<List<UnconfinedTestWithDetails>> = unconfinedTestDao.getAllUnconfinedTestsWithDetails(userId)
    override fun getTriaxialReports(userId: String): Flow<List<TriaxialTestWithDetails>> = triaxialTestDao.getAllTriaxialTestsWithDetails(userId)
    override fun getConsolidationReports(userId: String): Flow<List<ConsolidationTestWithDetails>> = consolidationTestDao.getAllConsolidationTestsWithDetails(userId)
    override fun getPermeabilityReports(userId: String): Flow<List<PermeabilityTestWithDetails>> = permeabilityDao.getAllPermeabilityTestsWithDetails(userId)
    override fun getMaterialStrengthReports(userId: String): Flow<List<MaterialStrengthTestWithDetails>> = materialStrengthDao.getAllMaterialStrengthTestsWithDetails(userId)
    override fun getResilientModulusReports(userId: String): Flow<List<ResilientModulusTestWithDetails>> = resilientModulusDao.getAllResilientModulusTestsWithDetails(userId)
    override fun getFwdReports(userId: String): Flow<List<FwdTestWithDetails>> = fwdDao.getAllFwdTestsWithDetails(userId)

    override fun getAggregateSgReports(userId: String): Flow<List<AggregateSgTestWithDetails>> = aggregateReportDao.getAllAggregateSgTestsWithDetails(userId)
    override fun getUnitWeightReports(userId: String): Flow<List<UnitWeightTestWithDetails>> = aggregateReportDao.getAllUnitWeightTestsWithDetails(userId)
    override fun getLaAbrasionReports(userId: String): Flow<List<LaAbrasionTest>> = laAbrasionDao.getAllLaAbrasionTestsWithDetails(userId)
    override fun getParticleShapeReports(userId: String): Flow<List<ParticleShapeTest>> = particleShapeDao.getAllParticleShapeTestsWithDetails(userId)
    override fun getSoundnessReports(userId: String): Flow<List<SoundnessTestWithDetails>> = soundnessDao.getAllSoundnessTestsWithDetails(userId)
    override fun getClayLumpsReports(userId: String): Flow<List<ClayLumpsTestWithDetails>> = clayLumpsDao.getAllClayLumpsTestsWithDetails(userId)
    override fun getSandEquivalentReports(userId: String): Flow<List<SandEquivalentTestWithDetails>> = sandEquivalentDao.getAllSandEquivalentTestsWithDetails(userId)
    override fun getOversizeCorrectionReports(userId: String): Flow<List<OversizeCorrectionTestWithDetails>> = oversizeCorrectionDao.getAllOversizeCorrectionTestsWithDetails(userId)

    override suspend fun deleteAtterbergReport(id: String, userId: String) { atterbergDao.deleteTestById(id, userId) }
    override suspend fun deleteSieveReport(id: String, userId: String) { sieveDao.deleteTestById(id, userId) }
    override suspend fun deleteHydrometerReport(id: String, userId: String) { hydrometerDao.deleteTestById(id, userId) }
    override suspend fun deleteSpecificGravityReport(id: String, userId: String) { specificGravityDao.deleteTestById(id, userId) }
    override suspend fun deleteProctorReport(id: String, userId: String) { proctorDao.deleteTestById(id, userId) }
    override suspend fun deleteSandConeReport(id: String, userId: String) { sandConeDao.deleteTestById(id, userId) }
    override suspend fun deleteCbrReport(id: String, userId: String) { cbrDao.deleteTestById(id, userId) }
    override suspend fun deleteDcpReport(id: String, userId: String) { dcpDao.deleteTestById(id, userId) }
    override suspend fun deleteDirectShearReport(id: String, userId: String) { directShearDao.deleteTestById(id, userId) }
    override suspend fun deleteUnconfinedReport(id: String, userId: String) { unconfinedTestDao.deleteTestById(id, userId) }
    override suspend fun deleteTriaxialReport(id: String, userId: String) { triaxialTestDao.deleteTestById(id, userId) }
    override suspend fun deleteConsolidationReport(id: String, userId: String) { consolidationTestDao.deleteTestById(id, userId) }
    override suspend fun deletePermeabilityReport(id: String, userId: String) { permeabilityDao.deleteTestById(id, userId) }
    override suspend fun deleteMaterialStrengthReport(id: String, userId: String) { materialStrengthDao.deleteTestById(id, userId) }
    override suspend fun deleteResilientModulusReport(id: String, userId: String) { resilientModulusDao.deleteTestById(id, userId) }
    override suspend fun deleteFwdReport(id: String, userId: String) { fwdDao.deleteTestById(id, userId) }
    override suspend fun deleteAggregateSgReport(id: String, userId: String) { aggregateReportDao.deleteAggregateSgTestById(id, userId) }
    override suspend fun deleteUnitWeightReport(id: String, userId: String) { aggregateReportDao.deleteUnitWeightTestById(id, userId) }
    override suspend fun deleteLaAbrasionReport(id: String, userId: String) { laAbrasionDao.deleteTestById(id, userId) }
    override suspend fun deleteParticleShapeReport(id: String, userId: String) { particleShapeDao.deleteTestById(id, userId) }
    override suspend fun deleteSoundnessReport(id: String, userId: String) { soundnessDao.deleteTestById(id, userId) }
    override suspend fun deleteClayLumpsReport(id: String, userId: String) { clayLumpsDao.deleteTestById(id, userId) }
    override suspend fun deleteSandEquivalentReport(id: String, userId: String) { sandEquivalentDao.deleteTestById(id, userId) }
    override suspend fun deleteOversizeCorrectionReport(id: String, userId: String) { oversizeCorrectionDao.deleteTestById(id, userId) }
}
