package com.example.soillab.repository

import android.util.Log
import com.example.soillab.data.*
import com.example.soillab.sync.SupabaseSyncManager
import com.example.soillab.ui.navigation.AppScreen
import kotlinx.serialization.json.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton
import com.example.soillab.liquidlimittest.*
import com.example.soillab.sieveanalysis.*
import com.example.soillab.proctor.*
import com.example.soillab.cbr.*
import com.example.soillab.fielddensity.*
import com.example.soillab.specificgravity.*
import com.example.soillab.aggquality.*
import com.example.soillab.aggregate.*
import com.example.soillab.hydrometer.*
import com.example.soillab.unconfined.*
import com.example.soillab.directshear.*
import com.example.soillab.triaxial.*
import com.example.soillab.consolidation.*
import com.example.soillab.permeability.*
import com.example.soillab.correction.*
import com.example.soillab.dcp.*
import com.example.soillab.strength.*
import com.example.soillab.resilientmodulus.*
import com.example.soillab.fwd.*
import com.example.soillab.relativesandtest.*
import com.example.soillab.asphalt.common.*

@Singleton
class BoreholeReportRepositoryImpl @Inject constructor(
    private val reportDao: ReportDao,
    private val reportSummaryDao: ReportSummaryDao,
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
    private val asphaltDao: AsphaltDao,
    private val syncManager: SupabaseSyncManager
) : BoreholeReportRepository {

    private val repositoryScope = CoroutineScope(Dispatchers.IO)
    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun deleteReport(summary: ReportSummary, userId: String) {
        // 1. Delete Locally
        reportSummaryDao.deleteReportSummary(summary.reportId, userId)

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
            
            // Asphalt
            AppScreen.MARSHALL_TEST.name -> asphaltDao.deleteMarshallTestById(testId, userId)
            AppScreen.MARSHALL_DESIGN.name -> asphaltDao.deleteMarshallDesignById(testId, userId)
            AppScreen.EXTRACTION_TEST.name -> asphaltDao.deleteExtractionTestById(testId, userId)
            AppScreen.GMM_TEST.name -> asphaltDao.deleteSuperpaveTestById(testId, userId)
            AppScreen.SGC_TEST.name -> asphaltDao.deleteSuperpaveTestById(testId, userId)
            AppScreen.CORE_DENSITY.name -> asphaltDao.deleteCoreDensityTestById(testId, userId)
            AppScreen.SPRAY_RATE.name -> asphaltDao.deleteSprayRateTestById(testId, userId)
            AppScreen.TSR_TEST.name -> asphaltDao.deleteTsrTestById(testId, userId)
            AppScreen.EXTRACTED_SIEVE.name -> asphaltDao.deleteExtractionSievingTestById(testId, userId)
            AppScreen.AGGREGATE_BLEND.name -> asphaltDao.deleteAggregateBlendTestById(testId, userId)
        }

        // 2. Delete from Cloud
        repositoryScope.launch {
            try {
                syncManager.deleteDocument("test_reports", "testId", testId)
            } catch (e: Exception) {
                Log.w("BoreholeRepo", "Cloud delete failed for report: $testId", e)
            }
        }
    }

    override suspend fun syncReport(summary: ReportSummary, userId: String): Result<Unit> {
        // Ensure boreholeId is valid UUID or null for Supabase (which uses UUID type for this column)
        val safeSummary = if (summary.boreholeId.isNullOrBlank()) {
            summary.copy(boreholeId = null)
        } else {
            summary
        }

        // 1. Sync the summary itself first
        val summaryResult = syncManager.syncDocument("report_summaries", safeSummary.copy(isSynced = true))
        if (summaryResult.isFailure) return summaryResult

        val screenType = try { AppScreen.valueOf(summary.testType) } catch (_: Exception) { null }
        if (screenType == null) {
            reportSummaryDao.updateSyncStatus(summary.reportId, userId, true)
            return Result.success(Unit)
        }

        val testId = summary.reportId
        
        // Polymorphic serialization to fix "Serializer for Any not found"
        val reportData: JsonElement? = when (screenType) {
            AppScreen.CBR_TEST -> {
                val single = cbrDao.getCbrTestById(testId, userId)
                if (single != null) Json.encodeToJsonElement(CbrTestWithDetails.serializer(), single)
                else {
                    val design = cbrDao.getDesignTestWithDetails(testId, userId)
                    if (design != null) Json.encodeToJsonElement(DesignCbrTestWithDetails.serializer(), design) else null
                }
            }
            AppScreen.PROCTOR_TEST -> proctorDao.getProctorTestWithDetails(testId, userId)?.let { Json.encodeToJsonElement(ProctorTestWithDetails.serializer(), it) }
            AppScreen.ATTERBERG_LIMITS_TEST -> atterbergDao.getAtterbergTestById(testId, userId)?.let { Json.encodeToJsonElement(AtterbergTestWithDetails.serializer(), it) }
            AppScreen.SIEVE_ANALYSIS -> sieveDao.getSieveTestWithDetails(testId, userId)?.let { Json.encodeToJsonElement(SieveTestWithDetails.serializer(), it) }
            AppScreen.FIELD_DENSITY -> sandConeDao.getSandConeTest(testId, userId)?.let { Json.encodeToJsonElement(SandConeTest.serializer(), it) }
            AppScreen.SPECIFIC_GRAVITY -> specificGravityDao.getSpecificGravityTest(testId, userId)?.let { Json.encodeToJsonElement(SpecificGravityTestWithDetails.serializer(), it) }
            AppScreen.LA_ABRASION_TEST -> laAbrasionDao.getLaAbrasionTestWithDetails(testId, userId)?.let { Json.encodeToJsonElement(LaAbrasionTest.serializer(), it) }
            AppScreen.SOUNDNESS_TEST -> soundnessDao.getSoundnessTestWithDetails(testId, userId)?.let { Json.encodeToJsonElement(SoundnessTestWithDetails.serializer(), it) }
            AppScreen.HYDROMETER -> hydrometerDao.getHydrometerTestWithDetails(testId, userId)?.let { Json.encodeToJsonElement(HydrometerTestDetails.serializer(), it) }
            AppScreen.UNCONFINED_TEST -> unconfinedTestDao.getUnconfinedTestWithDetails(testId, userId)?.let { Json.encodeToJsonElement(UnconfinedTestWithDetails.serializer(), it) }
            AppScreen.DIRECT_SHEAR -> directShearDao.getDirectShearTestWithDetails(testId, userId)?.let { Json.encodeToJsonElement(DirectShearTestWithDetails.serializer(), it) }
            AppScreen.TRIAXIAL_TEST -> triaxialTestDao.getTriaxialTestWithDetails(testId, userId)?.let { Json.encodeToJsonElement(TriaxialTestWithDetails.serializer(), it) }
            AppScreen.CONSOLIDATION_TEST -> consolidationTestDao.getConsolidationTestWithDetails(testId, userId)?.let { Json.encodeToJsonElement(ConsolidationTestWithDetails.serializer(), it) }
            AppScreen.PERMEABILITY -> permeabilityDao.getPermeabilityTestWithDetails(testId, userId)?.let { Json.encodeToJsonElement(PermeabilityTestWithDetails.serializer(), it) }
            AppScreen.OVERSIZE_CORRECTION -> oversizeCorrectionDao.getOversizeCorrectionTestWithDetails(testId, userId)?.let { Json.encodeToJsonElement(OversizeCorrectionTestWithDetails.serializer(), it) }
            AppScreen.AGGREGATE_SG -> aggregateReportDao.getAggregateSgTestById(testId, userId)?.let { Json.encodeToJsonElement(AggregateSgTestWithDetails.serializer(), it) }
            AppScreen.AGGREGATE_UNIT_WEIGHT -> aggregateReportDao.getUnitWeightTestById(testId, userId)?.let { Json.encodeToJsonElement(UnitWeightTestWithDetails.serializer(), it) }
            AppScreen.DCP -> dcpDao.getDcpTestWithDetails(testId, userId)?.let { Json.encodeToJsonElement(DcpTestWithDetails.serializer(), it) }
            AppScreen.PARTICLE_SHAPE_TEST -> particleShapeDao.getParticleShapeTestWithDetails(testId, userId)?.let { Json.encodeToJsonElement(ParticleShapeTest.serializer(), it) }
            AppScreen.CLAY_LUMPS_TEST -> clayLumpsDao.getClayLumpsTestWithDetails(testId, userId)?.let { Json.encodeToJsonElement(ClayLumpsTestWithDetails.serializer(), it) }
            AppScreen.SAND_EQUIVALENT_TEST -> sandEquivalentDao.getSandEquivalentTestWithDetails(testId, userId)?.let { Json.encodeToJsonElement(SandEquivalentTestWithDetails.serializer(), it) }
            AppScreen.RESILIENT_MODULUS -> resilientModulusDao.getResilientModulusTestWithDetails(testId, userId)?.let { Json.encodeToJsonElement(ResilientModulusTestWithDetails.serializer(), it) }
            AppScreen.RELATIVE_DENSITY -> relativeDensityDao.getRelativeDensityTest(testId, userId)?.let { Json.encodeToJsonElement(RelativeDensityTest.serializer(), it) }
            AppScreen.FWD -> fwdDao.getFwdTestWithDetails(testId, userId)?.let { Json.encodeToJsonElement(FwdTestWithDetails.serializer(), it) }
            AppScreen.MATERIAL_STRENGTH -> materialStrengthDao.getMaterialStrengthTestWithDetails(testId, userId)?.let { Json.encodeToJsonElement(MaterialStrengthTestWithDetails.serializer(), it) }
            
            // Asphalt Hub
            AppScreen.MARSHALL_TEST -> asphaltDao.getMarshallTestWithDetails(testId, userId)?.let { Json.encodeToJsonElement(MarshallTestWithDetails.serializer(), it) }
            AppScreen.MARSHALL_DESIGN -> asphaltDao.getMarshallDesignById(testId, userId)?.let { Json.encodeToJsonElement(MarshallDesignWithDetails.serializer(), MarshallDesignWithDetails(it)) }
            AppScreen.EXTRACTION_TEST -> asphaltDao.getExtractionTestById(testId, userId)?.let { Json.encodeToJsonElement(ExtractionTestWithDetails.serializer(), ExtractionTestWithDetails(it)) }
            AppScreen.GMM_TEST -> asphaltDao.getSuperpaveTestWithDetails(testId, userId)?.let { Json.encodeToJsonElement(SuperpaveTestWithDetails.serializer(), it) }
            AppScreen.SGC_TEST -> asphaltDao.getSuperpaveTestWithDetails(testId, userId)?.let { Json.encodeToJsonElement(SuperpaveTestWithDetails.serializer(), it) }
            AppScreen.CORE_DENSITY -> asphaltDao.getCoreDensityTestWithDetails(testId, userId)?.let { Json.encodeToJsonElement(CoreDensityTestWithDetails.serializer(), it) }
            AppScreen.SPRAY_RATE -> asphaltDao.getSprayRateTestWithDetails(testId, userId)?.let { Json.encodeToJsonElement(SprayRateTestWithDetails.serializer(), it) }
            AppScreen.TSR_TEST -> asphaltDao.getTsrTestWithDetails(testId, userId)?.let { Json.encodeToJsonElement(TsrTestWithDetails.serializer(), it) }
            AppScreen.EXTRACTED_SIEVE -> asphaltDao.getExtractionSievingTestWithDetails(testId, userId)?.let { Json.encodeToJsonElement(ExtractedSieveTestWithDetails.serializer(), it) }
            AppScreen.AGGREGATE_BLEND -> asphaltDao.getAggregateBlendWithDetails(testId, userId)?.let { Json.encodeToJsonElement(AggregateBlendWithDetails.serializer(), it) }
            
            else -> null
        }

        if (reportData == null) {
            reportSummaryDao.updateSyncStatus(testId, userId, true)
            return Result.success(Unit)
        }

        // Construct payload for Supabase 'test_reports' table
        val payload = buildJsonObject {
            put("testId", testId)
            put("userId", userId)
            if (summary.boreholeId != null) put("boreholeId", summary.boreholeId) else put("boreholeId", JsonNull)
            put("testType", summary.testType)
            put("data", reportData)
            put("updatedAt", System.currentTimeMillis())
        }

        val result = syncManager.upsertReportPayload(payload)

        if (result.isSuccess) {
            reportSummaryDao.updateSyncStatus(testId, userId, true)
        }
        return result
    }

    override suspend fun downloadReportDetails(summary: ReportSummary, userId: String): Result<Unit> {
        val response = syncManager.fetchDocument<JsonObject>("test_reports", "testId", summary.reportId)
            ?: return Result.failure(Exception("Report details not found in cloud"))

        val dataJson = response["data"] ?: return Result.failure(Exception("Missing data field in cloud response"))

        val screenType = try { AppScreen.valueOf(summary.testType) } catch (_: Exception) { null }
            ?: return Result.failure(Exception("Unknown test type: ${summary.testType}"))

        try {
            when (screenType) {
                AppScreen.ATTERBERG_LIMITS_TEST -> {
                    val data = json.decodeFromJsonElement<AtterbergTestWithDetails>(dataJson)
                    atterbergDao.saveCompleteTest(data.test, data.llSamples, data.plSamples, data.result!!)
                }
                AppScreen.SIEVE_ANALYSIS -> {
                    val data = json.decodeFromJsonElement<SieveTestWithDetails>(dataJson)
                    sieveDao.saveCompleteTest(data.test, data.sieves, data.result!!)
                }
                AppScreen.PROCTOR_TEST -> {
                    val data = json.decodeFromJsonElement<ProctorTestWithDetails>(dataJson)
                    proctorDao.saveCompleteTest(data.test, data.points, data.result!!)
                }
                AppScreen.CBR_TEST -> {
                    val isDesign = dataJson.jsonObject.containsKey("designTest")
                    if (isDesign) {
                        val data = json.decodeFromJsonElement<DesignCbrTestWithDetails>(dataJson)
                        cbrDao.saveCompleteDesignTest(data.designTest, data.specimens)
                    } else {
                        val data = json.decodeFromJsonElement<CbrTestWithDetails>(dataJson)
                        cbrDao.saveCompleteTest(data.test, data.points, data.result)
                    }
                }
                AppScreen.FIELD_DENSITY -> {
                    val data = json.decodeFromJsonElement<SandConeTest>(dataJson)
                    sandConeDao.saveTest(data)
                }
                AppScreen.SPECIFIC_GRAVITY -> {
                    val data = json.decodeFromJsonElement<SpecificGravityTestWithDetails>(dataJson)
                    specificGravityDao.saveCompleteTest(data.test, data.trials)
                }
                AppScreen.LA_ABRASION_TEST -> {
                    val data = json.decodeFromJsonElement<LaAbrasionTest>(dataJson)
                    laAbrasionDao.saveTest(data)
                }
                AppScreen.SOUNDNESS_TEST -> {
                    val data = json.decodeFromJsonElement<SoundnessTestWithDetails>(dataJson)
                    soundnessDao.saveCompleteTest(data.test, data.fractions)
                }
                AppScreen.HYDROMETER -> {
                    val data = json.decodeFromJsonElement<HydrometerTestDetails>(dataJson)
                    hydrometerDao.saveCompleteTest(data.test, data.readings, data.result!!)
                }
                AppScreen.UNCONFINED_TEST -> {
                    val data = json.decodeFromJsonElement<UnconfinedTestWithDetails>(dataJson)
                    unconfinedTestDao.insertTest(data.test)
                }
                AppScreen.DIRECT_SHEAR -> {
                    val data = json.decodeFromJsonElement<DirectShearTestWithDetails>(dataJson)
                    directShearDao.saveCompleteTest(data.test, data.specimens, data.result!!)
                }
                AppScreen.TRIAXIAL_TEST -> {
                    val data = json.decodeFromJsonElement<TriaxialTestWithDetails>(dataJson)
                    triaxialTestDao.saveCompleteTest(data.test, data.specimens, data.result!!)
                }
                AppScreen.CONSOLIDATION_TEST -> {
                    val data = json.decodeFromJsonElement<ConsolidationTestWithDetails>(dataJson)
                    consolidationTestDao.saveCompleteTest(data.test, data.readings, data.result!!)
                }
                AppScreen.PERMEABILITY -> {
                    val data = json.decodeFromJsonElement<PermeabilityTestWithDetails>(dataJson)
                    permeabilityDao.insertTest(data.test)
                }
                AppScreen.OVERSIZE_CORRECTION -> {
                    val data = json.decodeFromJsonElement<OversizeCorrectionTestWithDetails>(dataJson)
                    oversizeCorrectionDao.saveTest(data.test)
                }
                AppScreen.AGGREGATE_SG -> {
                    val data = json.decodeFromJsonElement<AggregateSgTestWithDetails>(dataJson)
                    aggregateReportDao.saveAggregateSgTest(data.test)
                }
                AppScreen.AGGREGATE_UNIT_WEIGHT -> {
                    val data = json.decodeFromJsonElement<UnitWeightTestWithDetails>(dataJson)
                    aggregateReportDao.saveUnitWeightTest(data.test)
                }
                AppScreen.DCP -> {
                    val data = json.decodeFromJsonElement<DcpTestWithDetails>(dataJson)
                    dcpDao.saveCompleteTest(data.test, data.readings, data.result!!)
                }
                AppScreen.PARTICLE_SHAPE_TEST -> {
                    val data = json.decodeFromJsonElement<ParticleShapeTest>(dataJson)
                    particleShapeDao.saveTest(data)
                }
                AppScreen.CLAY_LUMPS_TEST -> {
                    val data = json.decodeFromJsonElement<ClayLumpsTestWithDetails>(dataJson)
                    clayLumpsDao.saveCompleteTest(data.test, data.fractions)
                }
                AppScreen.SAND_EQUIVALENT_TEST -> {
                    val data = json.decodeFromJsonElement<SandEquivalentTestWithDetails>(dataJson)
                    sandEquivalentDao.saveCompleteTest(data.test, data.readings)
                }
                AppScreen.RESILIENT_MODULUS -> {
                    val data = json.decodeFromJsonElement<ResilientModulusTestWithDetails>(dataJson)
                    resilientModulusDao.saveCompleteTest(data.test, data.points, data.result!!)
                }
                AppScreen.RELATIVE_DENSITY -> {
                    val data = json.decodeFromJsonElement<RelativeDensityTest>(dataJson)
                    relativeDensityDao.saveTest(data)
                }
                AppScreen.FWD -> {
                    val data = json.decodeFromJsonElement<FwdTestWithDetails>(dataJson)
                    fwdDao.saveCompleteTest(data.test, data.readings, data.result!!)
                }
                AppScreen.MATERIAL_STRENGTH -> {
                    val data = json.decodeFromJsonElement<MaterialStrengthTestWithDetails>(dataJson)
                    materialStrengthDao.insertTest(data.test)
                }
                
                // Asphalt
                AppScreen.MARSHALL_TEST -> {
                    val data = json.decodeFromJsonElement<MarshallTestWithDetails>(dataJson)
                    asphaltDao.saveMarshallTest(data.test, data.specimens)
                }
                AppScreen.MARSHALL_DESIGN -> {
                    val data = json.decodeFromJsonElement<MarshallDesignWithDetails>(dataJson)
                    asphaltDao.saveMarshallDesign(data.design)
                }
                AppScreen.EXTRACTION_TEST -> {
                    val data = json.decodeFromJsonElement<ExtractionTestWithDetails>(dataJson)
                    asphaltDao.saveExtractionTest(data.test)
                }
                AppScreen.GMM_TEST -> {
                    val data = json.decodeFromJsonElement<SuperpaveTestWithDetails>(dataJson)
                    asphaltDao.saveSuperpaveTest(data.test, data.gmmSpecimens)
                }
                AppScreen.SGC_TEST -> {
                    val data = json.decodeFromJsonElement<SuperpaveTestWithDetails>(dataJson)
                    asphaltDao.saveSuperpaveTest(data.test, data.gmmSpecimens)
                }
                AppScreen.CORE_DENSITY -> {
                    val data = json.decodeFromJsonElement<CoreDensityTestWithDetails>(dataJson)
                    asphaltDao.saveCoreDensityTest(data.test, data.specimens)
                }
                AppScreen.SPRAY_RATE -> {
                    val data = json.decodeFromJsonElement<SprayRateTestWithDetails>(dataJson)
                    asphaltDao.saveSprayRateTest(data.test, data.trays)
                }
                AppScreen.TSR_TEST -> {
                    val data = json.decodeFromJsonElement<TsrTestWithDetails>(dataJson)
                    asphaltDao.saveTsrTest(data.test, data.specimens)
                }
                AppScreen.EXTRACTED_SIEVE -> {
                    val data = json.decodeFromJsonElement<ExtractedSieveTestWithDetails>(dataJson)
                    asphaltDao.saveExtractionSievingTest(data.test, data.sieves)
                }
                AppScreen.AGGREGATE_BLEND -> {
                    val data = json.decodeFromJsonElement<AggregateBlendWithDetails>(dataJson)
                    asphaltDao.saveAggregateBlendTest(data.test, data.bins, data.trials)
                }
                
                else -> return Result.failure(Exception("Download not supported for ${screenType.name}"))
            }

            reportSummaryDao.updateSyncStatus(summary.reportId, userId, true)
            return Result.success(Unit)
        } catch (e: Exception) {
            Log.e("BoreholeRepo", "Failed to decode/save report ${summary.reportId}", e)
            return Result.failure(e)
        }
    }

    override suspend fun loadSampleData(boreholeId: String, userId: String) {
        // Implementation for loading sample data if needed
    }

    fun getReportsForBorehole(boreholeId: String, userId: String): Flow<List<ReportSummary>> =
        reportSummaryDao.getReportSummariesForBorehole(boreholeId, userId)
}
