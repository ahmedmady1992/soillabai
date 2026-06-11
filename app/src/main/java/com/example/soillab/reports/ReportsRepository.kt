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
