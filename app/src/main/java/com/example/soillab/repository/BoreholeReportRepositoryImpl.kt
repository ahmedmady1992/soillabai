package com.example.soillab.repository

import android.util.Log
import com.example.soillab.data.*
import com.example.soillab.sync.FirestoreSyncManager
import com.example.soillab.ui.navigation.AppScreen
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BoreholeReportRepositoryImpl @Inject constructor(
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
    private val relativeDensityDao: RelativeDensityDao,
    private val syncManager: FirestoreSyncManager
) : BoreholeReportRepository {

    private val repositoryScope = CoroutineScope(Dispatchers.IO)

    override suspend fun deleteReport(summary: ReportSummary, userId: String) {
        // 1. Delete Locally
        reportDao.deleteReportSummary(summary.reportId, userId)

        val testId = summary.reportId
        when (summary.testType) {
            AppScreen.ATTERBERG_LIMITS_TEST.name -> atterbergDao.deleteTestById(testId, userId)
            AppScreen.SIEVE_ANALYSIS.name -> sieveDao.deleteTestById(testId, userId)
            AppScreen.PROCTOR_TEST.name -> proctorDao.deleteTestById(testId, userId)
            AppScreen.CBR_TEST.name -> cbrDao.deleteTestById(testId, userId)
            AppScreen.FIELD_DENSITY.name -> sandConeDao.deleteTestById(testId, userId)
            AppScreen.SPECIFIC_GRAVITY.name -> specificGravityDao.deleteTestById(testId, userId)
            AppScreen.AGGREGATE_SG.name -> aggregateReportDao.deleteAggregateSgTestById(testId, userId)
            AppScreen.AGGREGATE_UNIT_WEIGHT.name -> aggregateReportDao.deleteUnitWeightTestById(testId, userId)
            AppScreen.HYDROMETER.name -> hydrometerDao.deleteTestById(testId, userId)
            AppScreen.UNCONFINED_TEST.name -> unconfinedTestDao.deleteTestById(testId, userId)
            AppScreen.DIRECT_SHEAR.name -> directShearDao.deleteTestById(testId, userId)
            AppScreen.TRIAXIAL_TEST.name -> triaxialTestDao.deleteTestById(testId, userId)
            AppScreen.CONSOLIDATION_TEST.name -> consolidationTestDao.deleteTestById(testId, userId)
            AppScreen.MATERIAL_STRENGTH.name -> materialStrengthDao.deleteTestById(testId, userId)
            AppScreen.PERMEABILITY.name -> permeabilityDao.deleteTestById(testId, userId)
            AppScreen.CLAY_LUMPS_TEST.name -> clayLumpsDao.deleteTestById(testId, userId)
            AppScreen.LA_ABRASION_TEST.name -> laAbrasionDao.deleteTestById(testId, userId)
            AppScreen.PARTICLE_SHAPE_TEST.name -> particleShapeDao.deleteTestById(testId, userId)
            AppScreen.SAND_EQUIVALENT_TEST.name -> sandEquivalentDao.deleteTestById(testId, userId)
            AppScreen.SOUNDNESS_TEST.name -> soundnessDao.deleteTestById(testId, userId)
            AppScreen.DCP.name -> dcpDao.deleteTestById(testId, userId)
            AppScreen.FWD.name -> fwdDao.deleteTestById(testId, userId)
            AppScreen.OVERSIZE_CORRECTION.name -> oversizeCorrectionDao.deleteTestById(testId, userId)
            AppScreen.RESILIENT_MODULUS.name -> resilientModulusDao.deleteTestById(testId, userId)
            AppScreen.RELATIVE_DENSITY.name -> relativeDensityDao.deleteTestById(testId, userId)
        }

        // 2. Delete from Cloud
        repositoryScope.launch {
            try {
                syncManager.deleteDocument("users/$userId/reports", testId)
            } catch (e: Exception) {
                Log.w("BoreholeRepo", "Cloud delete failed for report: $testId", e)
            }
        }
    }

    override suspend fun loadSampleData(boreholeId: String, userId: String) {
        // Implementation for loading sample data if needed
    }

    fun getReportsForBorehole(boreholeId: String, userId: String): Flow<List<ReportSummary>> =
        reportDao.getReportSummariesForBorehole(boreholeId, userId)
}
