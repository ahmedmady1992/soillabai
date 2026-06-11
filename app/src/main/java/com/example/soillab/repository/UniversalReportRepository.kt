package com.example.soillab.repository

import com.example.soillab.data.*
import com.example.soillab.aggquality.ClayLumpsTestWithDetails
import com.example.soillab.aggquality.ClayLumpsTest
import com.example.soillab.ui.navigation.AppScreen
import kotlinx.coroutines.flow.firstOrNull
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UniversalReportRepository @Inject constructor(
    private val reportDao: ReportDao,
    private val atterbergDao: AtterbergDao,
    private val sieveDao: SieveDao,
    private val proctorDao: ProctorDao,
    private val cbrDao: CbrDao,
    private val sandConeDao: SandConeDao,
    private val specificGravityDao: SpecificGravityDao,
    private val aggregateReportDao: AggregateReportDao,
    private val hydrometerDao: HydrometerDao,
    private val unconfinedTestDao: UnconfinedTestDao,
    private val directShearDao: DirectShearDao,
    private val triaxialTestDao: TriaxialTestDao,
    private val consolidationTestDao: ConsolidationTestDao,
    private val permeabilityDao: PermeabilityDao,
    private val materialStrengthDao: MaterialStrengthDao,
    private val resilientModulusDao: ResilientModulusDao,
    private val fwdDao: FwdDao,
    private val oversizeCorrectionDao: OversizeCorrectionDao,
    private val laAbrasionDao: LaAbrasionDao,
    private val particleShapeDao: ParticleShapeDao,
    private val soundnessDao: SoundnessDao,
    private val clayLumpsDao: ClayLumpsDao,
    private val sandEquivalentDao: SandEquivalentDao,
    private val dcpDao: DcpDao,
    private val reportSummaryDao: ReportSummaryDao
) {

    suspend fun getFullReportMarkdown(reportId: String, userId: String): String? {
        val summary = reportSummaryDao.searchReports(reportId, userId).firstOrNull()?.find { it.reportId == reportId }
            ?: return null
            
        val type = try { AppScreen.valueOf(summary.testType) } catch (e: Exception) { null } ?: return "Unknown Test Type"

        return when (type) {
            AppScreen.ATTERBERG_LIMITS_TEST -> atterbergDao.getAtterbergTestById(reportId, userId)?.toMarkdown()
            AppScreen.SIEVE_ANALYSIS -> sieveDao.getSieveTestWithDetails(reportId, userId)?.toMarkdown()
            AppScreen.PROCTOR_TEST -> proctorDao.getProctorTestWithDetails(reportId, userId)?.toMarkdown()
            AppScreen.CBR_TEST -> cbrDao.getCbrTestById(reportId, userId)?.toMarkdown()
            AppScreen.FIELD_DENSITY -> sandConeDao.getSandConeTest(reportId, userId)?.toMarkdown()
            AppScreen.SPECIFIC_GRAVITY -> specificGravityDao.getSpecificGravityTest(reportId, userId)?.toMarkdown()
            AppScreen.AGGREGATE_SG -> aggregateReportDao.getAggregateSgTest(reportId, userId)?.toMarkdown()
            AppScreen.AGGREGATE_UNIT_WEIGHT -> aggregateReportDao.getUnitWeightTest(reportId, userId)?.toMarkdown()
            AppScreen.HYDROMETER -> hydrometerDao.getHydrometerTestWithDetails(reportId, userId)?.toMarkdown()
            AppScreen.UNCONFINED_TEST -> unconfinedTestDao.getUnconfinedTestWithDetails(reportId, userId)?.toMarkdown()
            AppScreen.DIRECT_SHEAR -> directShearDao.getDirectShearTestWithDetails(reportId, userId)?.toMarkdown()
            AppScreen.TRIAXIAL_TEST -> triaxialTestDao.getTriaxialTestWithDetails(reportId, userId)?.toMarkdown()
            AppScreen.CONSOLIDATION_TEST -> consolidationTestDao.getConsolidationTestWithDetails(reportId, userId)?.toMarkdown()
            AppScreen.PERMEABILITY -> permeabilityDao.getPermeabilityTestWithDetails(reportId, userId)?.toMarkdown()
            AppScreen.CLAY_LUMPS_TEST -> clayLumpsDao.getClayLumpsTestWithDetails(reportId, userId)?.toMarkdown()
            AppScreen.LA_ABRASION_TEST -> laAbrasionDao.getLaAbrasionTestWithDetails(reportId, userId)?.toMarkdown()
            AppScreen.PARTICLE_SHAPE_TEST -> particleShapeDao.getParticleShapeTestWithDetails(reportId, userId)?.toMarkdown()
            AppScreen.SAND_EQUIVALENT_TEST -> sandEquivalentDao.getSandEquivalentTestWithDetails(reportId, userId)?.toMarkdown()
            AppScreen.SOUNDNESS_TEST -> soundnessDao.getSoundnessTestWithDetails(reportId, userId)?.toMarkdown()
            AppScreen.DCP -> dcpDao.getDcpTestWithDetails(reportId, userId)?.toMarkdown()
            AppScreen.FWD -> fwdDao.getFwdTestWithDetails(reportId, userId)?.toMarkdown()
            AppScreen.OVERSIZE_CORRECTION -> oversizeCorrectionDao.getOversizeCorrectionTestWithDetails(reportId, userId)?.toMarkdown()
            AppScreen.RESILIENT_MODULUS -> resilientModulusDao.getResilientModulusTestWithDetails(reportId, userId)?.toMarkdown()
            AppScreen.MATERIAL_STRENGTH -> materialStrengthDao.getMaterialStrengthTestWithDetails(reportId, userId)?.toMarkdown()
            else -> "Data conversion for this test is not yet implemented."
        }
    }
}
