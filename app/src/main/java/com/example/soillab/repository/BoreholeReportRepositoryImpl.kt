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
import com.example.soillab.data.TestInfo
import com.example.soillab.data.TriaxialTestDao
import com.example.soillab.data.UnconfinedTestDao
import com.example.soillab.liquidlimittest.AtterbergReport
import com.example.soillab.liquidlimittest.CalculationResult
import com.example.soillab.liquidlimittest.LiquidLimitSample
import com.example.soillab.liquidlimittest.PlasticLimitSample
import com.example.soillab.sieveanalysis.ClassificationParameters
import com.example.soillab.sieveanalysis.Sieve
import com.example.soillab.sieveanalysis.SieveAnalysisReport
import com.example.soillab.sieveanalysis.SieveCalculationResult
import com.example.soillab.ui.navigation.AppScreen
import com.example.soillab.unconfined.UnconfinedTestData
import com.example.soillab.unconfined.UnconfinedTestReport
import com.example.soillab.unconfined.UnconfinedTestResult
import java.util.UUID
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
        // 1. Delete the summary first. This immediately removes it from the list.
        reportDao.deleteReportSummary(summary.reportId)

        // 2. Delete the detailed report from its specific table.
        when (summary.testType) {
            AppScreen.ATTERBERG_LIMITS_TEST.name -> atterbergDao.deleteAtterbergReportById(summary.reportId)
            AppScreen.SIEVE_ANALYSIS.name -> sieveDao.deleteSieveReportById(summary.reportId)
            AppScreen.PROCTOR_TEST.name -> proctorDao.deleteProctorReportById(summary.reportId)
            AppScreen.CBR_TEST.name -> cbrDao.deleteCbrReportById(summary.reportId)
            AppScreen.FIELD_DENSITY.name -> sandConeDao.deleteSandConeReportById(summary.reportId)
            AppScreen.SPECIFIC_GRAVITY.name -> specificGravityDao.deleteSpecificGravityReportById(summary.reportId)
            AppScreen.AGGREGATE_SG.name -> aggregateReportDao.deleteAggregateSgReportById(summary.reportId)
            AppScreen.AGGREGATE_UNIT_WEIGHT.name -> aggregateReportDao.deleteUnitWeightReportById(summary.reportId)
            AppScreen.HYDROMETER.name -> hydrometerDao.deleteHydrometerReportById(summary.reportId)
            AppScreen.UNCONFINED_TEST.name -> unconfinedTestDao.deleteUnconfinedTestReportById(summary.reportId)
            AppScreen.DIRECT_SHEAR.name -> directShearDao.deleteDirectShearReportById(summary.reportId)
            AppScreen.TRIAXIAL_TEST.name -> triaxialTestDao.deleteTriaxialTestReportById(summary.reportId)
            AppScreen.CONSOLIDATION_TEST.name -> consolidationTestDao.deleteConsolidationTestReportById(summary.reportId)
            AppScreen.MATERIAL_STRENGTH.name -> materialStrengthDao.deleteMaterialStrengthReportById(summary.reportId)
            AppScreen.PERMEABILITY.name -> permeabilityDao.deletePermeabilityReportById(summary.reportId)
            AppScreen.CLAY_LUMPS_TEST.name -> clayLumpsDao.deleteClayLumpsReportById(summary.reportId)
            AppScreen.LA_ABRASION_TEST.name -> laAbrasionDao.deleteLAAbrasionReportById(summary.reportId)
            AppScreen.PARTICLE_SHAPE_TEST.name -> particleShapeDao.deleteParticleShapeReportById(summary.reportId)
            AppScreen.SAND_EQUIVALENT_TEST.name -> sandEquivalentDao.deleteSandEquivalentReportById(summary.reportId)
            AppScreen.SOUNDNESS_TEST.name -> soundnessDao.deleteSoundnessReportById(summary.reportId)
            AppScreen.DCP.name -> dcpDao.deleteDCPReportById(summary.reportId)
            AppScreen.FWD.name -> fwdDao.deleteFWDReportById(summary.reportId)
            AppScreen.OVERSIZE_CORRECTION.name -> oversizeCorrectionDao.deleteOversizeCorrectionReportById(summary.reportId)
            AppScreen.RESILIENT_MODULUS.name -> resilientModulusDao.deleteResilientModulusReportById(summary.reportId)
            else -> { /* No operation for undefined types */ }
        }
    }

    override suspend fun loadSampleData(boreholeId: String) {
        // TODO: Add sample data for all other test types

        // Atterberg Limits
        val atterbergReport = AtterbergReport(
            id = UUID.randomUUID().toString(),
            boreholeId = boreholeId,
            testInfo = TestInfo(sampleNo = "ATT-S1", testedBy = "Lab Tech 1"),
            llSamples = listOf(
                LiquidLimitSample(1, "30", "25.5"),
                LiquidLimitSample(2, "25", "28.0"),
                LiquidLimitSample(3, "20", "30.5")
            ),
            plSamples = listOf(
                PlasticLimitSample(1, "22.1"),
                PlasticLimitSample(2, "22.3")
            ),
            calculationResult = CalculationResult(liquidLimit = 27.5f, plasticLimit = 22.2f, plasticityIndex = 5.3f)
        )
        atterbergDao.insertAtterbergReport(atterbergReport)
        reportDao.insertReportSummary(
            ReportSummary(
                reportId = atterbergReport.id,
                boreholeId = boreholeId,
                testType = AppScreen.ATTERBERG_LIMITS_TEST.name,
                sampleNo = "ATT-S1",
                testDate = System.currentTimeMillis().toString(),
                summaryText = "LL: 27.5, PI: 5.3"
            )
        )

        // Sieve Analysis
        val sieveReport = SieveAnalysisReport(
            id = UUID.randomUUID().toString(),
            boreholeId = boreholeId,
            testInfo = TestInfo(sampleNo = "SIEVE-S2", testedBy = "Lab Tech 2"),
            parameters = ClassificationParameters(initialWeight = "1500.0", isWashed = true, dryWeightAfterWash = "1450.0"),
            sieves = listOf(
                Sieve(name = "No. 4", sizeMm = 4.75, retainedWeight = "150.0"),
                Sieve(name = "No. 10", sizeMm = 2.0, retainedWeight = "300.0"),
                Sieve(name = "No. 40", sizeMm = 0.425, retainedWeight = "500.0"),
                Sieve(name = "No. 200", sizeMm = 0.075, retainedWeight = "400.0"),
                Sieve(isPan = true, retainedWeight = "50.0")
            ),
            result = SieveCalculationResult(percentGravel = 10.0, percentSand = 53.3, percentFines = 36.7)
        )
        sieveDao.insertSieveAnalysisReport(sieveReport)
        reportDao.insertReportSummary(
            ReportSummary(
                reportId = sieveReport.id,
                boreholeId = boreholeId,
                testType = AppScreen.SIEVE_ANALYSIS.name,
                sampleNo = "SIEVE-S2",
                testDate = System.currentTimeMillis().toString(),
                summaryText = "Gravel: 10.0%, Sand: 53.3%, Fines: 36.7%"
            )
        )

        // Unconfined Compression Test
        val unconfinedReport = UnconfinedTestReport(
            id = UUID.randomUUID().toString(),
            boreholeId = boreholeId,
            testInfo = TestInfo(sampleNo = "UC-S3", testedBy = "Lab Tech 1"),
            data = UnconfinedTestData(maxLoad = "1500", axialDeformation = "10.5"),
            result = UnconfinedTestResult(unconfinedCompressiveStrength = 378.0, shearStrength = 189.0)
        )
        unconfinedTestDao.insertUnconfinedTestReport(unconfinedReport)
        reportDao.insertReportSummary(
            ReportSummary(
                reportId = unconfinedReport.id,
                boreholeId = boreholeId,
                testType = AppScreen.UNCONFINED_TEST.name,
                sampleNo = "UC-S3",
                testDate = System.currentTimeMillis().toString(),
                summaryText = "Qu: 378.0 kPa, Su: 189.0 kPa"
            )
        )
    }
}
