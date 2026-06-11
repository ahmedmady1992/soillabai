package com.example.soillab.repository

import com.example.soillab.data.AggregateReportDao
import com.example.soillab.data.AtterbergDao
import com.example.soillab.data.CbrDao
import com.example.soillab.data.ClayLumpsDao
import com.example.soillab.data.ConsolidationTestDao
import com.example.soillab.data.DcpDao
import com.example.soillab.data.DirectShearDao
import com.example.soillab.data.FwdDao
import com.example.soillab.data.HydrometerDao
import com.example.soillab.data.LaAbrasionDao
import com.example.soillab.data.MaterialStrengthDao
import com.example.soillab.data.OversizeCorrectionDao
import com.example.soillab.data.ParticleShapeDao
import com.example.soillab.data.PermeabilityDao
import com.example.soillab.data.ProctorDao
import com.example.soillab.data.ReportDao
import com.example.soillab.data.ReportSummary
import com.example.soillab.data.ResilientModulusDao
import com.example.soillab.data.SandConeDao
import com.example.soillab.data.SandEquivalentDao
import com.example.soillab.data.SieveDao
import com.example.soillab.data.SoundnessDao
import com.example.soillab.data.SpecificGravityDao
import com.example.soillab.data.TriaxialTestDao
import com.example.soillab.data.UnconfinedTestDao
import com.example.soillab.sync.FirestoreSyncManager
import com.example.soillab.ui.navigation.AppScreen
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReportRepositoryImpl @Inject constructor(
    private val reportDao: ReportDao,
    private val syncManager: FirestoreSyncManager,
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
    private val dcpDao: DcpDao
) : ReportRepository {

    override suspend fun deleteReport(summary: ReportSummary, userId: String) {
        // 1. Delete the summary first. This immediately removes it from the list.
        reportDao.deleteReportSummary(summary.reportId, userId)
        val summaryPath = "users/$userId/report_summaries"
        syncManager.deleteDocument(summaryPath, summary.reportId)

        // 2. Delete the detailed report from its specific table.
        val testPath = "users/$userId/tests/${summary.testType}"
        syncManager.deleteDocument(testPath, summary.reportId)

        when (summary.testType) {
            AppScreen.ATTERBERG_LIMITS_TEST.name -> atterbergDao.deleteTestById(summary.reportId, userId)
            AppScreen.SIEVE_ANALYSIS.name -> sieveDao.deleteTestById(summary.reportId, userId)
            AppScreen.PROCTOR_TEST.name -> proctorDao.deleteTestById(summary.reportId, userId)
            AppScreen.CBR_TEST.name -> cbrDao.deleteTestById(summary.reportId, userId)
            AppScreen.FIELD_DENSITY.name -> sandConeDao.deleteTestById(summary.reportId, userId)
            AppScreen.SPECIFIC_GRAVITY.name -> specificGravityDao.deleteTestById(summary.reportId, userId)
            AppScreen.AGGREGATE_SG.name -> aggregateReportDao.deleteAggregateSgTestById(summary.reportId, userId)
            AppScreen.AGGREGATE_UNIT_WEIGHT.name -> aggregateReportDao.deleteUnitWeightTestById(summary.reportId, userId)
            AppScreen.HYDROMETER.name -> hydrometerDao.deleteTestById(summary.reportId, userId)
            AppScreen.UNCONFINED_TEST.name -> unconfinedTestDao.deleteTestById(summary.reportId, userId)
            AppScreen.DIRECT_SHEAR.name -> directShearDao.deleteTestById(summary.reportId, userId)
            AppScreen.TRIAXIAL_TEST.name -> triaxialTestDao.deleteTestById(summary.reportId, userId)
            AppScreen.CONSOLIDATION_TEST.name -> consolidationTestDao.deleteTestById(summary.reportId, userId)
            AppScreen.MATERIAL_STRENGTH.name -> materialStrengthDao.deleteTestById(summary.reportId, userId)
            AppScreen.PERMEABILITY.name -> permeabilityDao.deleteTestById(summary.reportId, userId)
            AppScreen.CLAY_LUMPS_TEST.name -> clayLumpsDao.deleteTestById(summary.reportId, userId)
            AppScreen.LA_ABRASION_TEST.name -> laAbrasionDao.deleteTestById(summary.reportId, userId)
            AppScreen.PARTICLE_SHAPE_TEST.name -> particleShapeDao.deleteTestById(summary.reportId, userId)
            AppScreen.SAND_EQUIVALENT_TEST.name -> sandEquivalentDao.deleteTestById(summary.reportId, userId)
            AppScreen.SOUNDNESS_TEST.name -> soundnessDao.deleteTestById(summary.reportId, userId)
            AppScreen.DCP.name -> dcpDao.deleteTestById(summary.reportId, userId)
            AppScreen.FWD.name -> fwdDao.deleteTestById(summary.reportId, userId)
            AppScreen.OVERSIZE_CORRECTION.name -> oversizeCorrectionDao.deleteTestById(summary.reportId, userId)
            AppScreen.RESILIENT_MODULUS.name -> resilientModulusDao.deleteTestById(summary.reportId, userId)
            else -> { /* No operation for undefined types */ }
        }
    }
}