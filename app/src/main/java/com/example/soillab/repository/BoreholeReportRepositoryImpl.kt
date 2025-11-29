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
import com.example.soillab.ui.navigation.AppScreen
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
    private val dcpDao: DcpDao
) : BoreholeReportRepository {

    override suspend fun deleteReport(summary: ReportSummary) {
        reportDao.deleteReportSummary(summary.reportId)

        when (summary.testType) {
            AppScreen.ATTERBERG_LIMITS_TEST.name -> atterbergDao.deleteTestById(summary.reportId)
            AppScreen.SIEVE_ANALYSIS.name -> sieveDao.deleteTestById(summary.reportId)
            AppScreen.PROCTOR_TEST.name -> proctorDao.deleteTestById(summary.reportId)
            AppScreen.CBR_TEST.name -> cbrDao.deleteTestById(summary.reportId)
            AppScreen.FIELD_DENSITY.name -> sandConeDao.deleteTestById(summary.reportId)
            AppScreen.SPECIFIC_GRAVITY.name -> specificGravityDao.deleteTestById(summary.reportId)
            AppScreen.AGGREGATE_SG.name -> aggregateReportDao.deleteAggregateSgTestById(summary.reportId)
            AppScreen.AGGREGATE_UNIT_WEIGHT.name -> aggregateReportDao.deleteUnitWeightTestById(summary.reportId)
            AppScreen.HYDROMETER.name -> hydrometerDao.deleteTestById(summary.reportId)
            AppScreen.UNCONFINED_TEST.name -> unconfinedTestDao.deleteTestById(summary.reportId)
            AppScreen.DIRECT_SHEAR.name -> directShearDao.deleteTestById(summary.reportId)
            AppScreen.TRIAXIAL_TEST.name -> triaxialTestDao.deleteTestById(summary.reportId)
            AppScreen.CONSOLIDATION_TEST.name -> consolidationTestDao.deleteTestById(summary.reportId)
            AppScreen.MATERIAL_STRENGTH.name -> materialStrengthDao.deleteTestById(summary.reportId)
            AppScreen.PERMEABILITY.name -> permeabilityDao.deleteTestById(summary.reportId)
            AppScreen.CLAY_LUMPS_TEST.name -> clayLumpsDao.deleteTestById(summary.reportId)
            AppScreen.LA_ABRASION_TEST.name -> laAbrasionDao.deleteTestById(summary.reportId)
            AppScreen.PARTICLE_SHAPE_TEST.name -> particleShapeDao.deleteTestById(summary.reportId)
            AppScreen.SAND_EQUIVALENT_TEST.name -> sandEquivalentDao.deleteTestById(summary.reportId)
            AppScreen.SOUNDNESS_TEST.name -> soundnessDao.deleteTestById(summary.reportId)
            AppScreen.DCP.name -> dcpDao.deleteTestById(summary.reportId)
            AppScreen.FWD.name -> fwdDao.deleteTestById(summary.reportId)
            AppScreen.OVERSIZE_CORRECTION.name -> oversizeCorrectionDao.deleteTestById(summary.reportId)
            AppScreen.RESILIENT_MODULUS.name -> resilientModulusDao.deleteTestById(summary.reportId)
            else -> { /* No operation for undefined types */ }
        }
    }

    override suspend fun loadSampleData(boreholeId: String) {
        // Sample data loading is temporarily disabled due to model updates
    }
}
