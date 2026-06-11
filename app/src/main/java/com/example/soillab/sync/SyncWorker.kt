package com.example.soillab.sync

import android.content.Context
import android.util.Log
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.ListenableWorker.Result
import com.example.soillab.data.*
import com.example.soillab.project.ProjectDao
import com.example.soillab.ui.auth.UserManager
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first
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
import kotlinx.serialization.json.*

@HiltWorker
class SyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted workerParams: WorkerParameters,
    private val projectDao: ProjectDao,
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
    private val userManager: UserManager,
    private val syncManager: SupabaseSyncManager
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        val userId = userManager.userId ?: return Result.failure()

        try {
            // 1. Sync Projects
            projectDao.getAllProjects(userId).first().filter { !it.isSynced }.forEach { project ->
                if (syncManager.syncDocument("projects", project).isSuccess) {
                    projectDao.insertProject(project.copy(isSynced = true))
                }
            }

            // 2. Sync Boreholes
            projectDao.getAllBoreholes(userId).first().filter { !it.isSynced }.forEach { borehole ->
                if (syncManager.syncDocument("boreholes", borehole).isSuccess) {
                    projectDao.insertBorehole(borehole.copy(isSynced = true))
                }
            }

            // 3. Sync Laboratory Tests (Details)
            syncLaboratoryTests(userId)

            // 4. Sync Report Summaries (Last, so they point to synced data)
            reportSummaryDao.getAllRecentSummaries(userId).first().filter { !it.isSynced }.forEach { summary ->
                if (syncManager.syncDocument("report_summaries", summary).isSuccess) {
                    reportSummaryDao.updateSyncStatus(summary.reportId, userId, true)
                }
            }

            return Result.success()
        } catch (e: Exception) {
            Log.e("SyncWorker", "Periodic sync failed", e)
            return Result.retry()
        }
    }

    private suspend fun syncLaboratoryTests(userId: String) {
        // Atterberg
        atterbergDao.getAllAtterbergTestsWithDetails(userId).first().filter { !it.test.isSynced }.forEach {
            val data = Json.encodeToJsonElement(AtterbergTestWithDetails.serializer(), it)
            if (syncReportData(it.test.testId, userId, it.test.boreholeId, "ATTERBERG_LIMITS_TEST", data)) {
                atterbergDao.insertTest(it.test.copy(isSynced = true))
            }
        }
        
        // Sieve
        sieveDao.getAllSieveTestsWithDetails(userId).first().filter { !it.test.isSynced }.forEach {
            val data = Json.encodeToJsonElement(SieveTestWithDetails.serializer(), it)
            if (syncReportData(it.test.testId, userId, it.test.boreholeId, "SIEVE_ANALYSIS", data)) {
                sieveDao.insertTest(it.test.copy(isSynced = true))
            }
        }

        // Proctor
        proctorDao.getAllProctorTestsWithDetails(userId).first().filter { !it.test.isSynced }.forEach {
            val data = Json.encodeToJsonElement(ProctorTestWithDetails.serializer(), it)
            if (syncReportData(it.test.testId, userId, it.test.boreholeId, "PROCTOR_TEST", data)) {
                proctorDao.insertTest(it.test.copy(isSynced = true))
            }
        }

        // CBR (Single)
        cbrDao.getAllCbrTestsWithDetails(userId).first().filter { !it.test.isSynced }.forEach {
            val data = Json.encodeToJsonElement(CbrTestWithDetails.serializer(), it)
            if (syncReportData(it.test.testId, userId, it.test.boreholeId, "CBR_TEST", data)) {
                cbrDao.saveTest(it.test.copy(isSynced = true))
            }
        }

        // CBR (Design)
        cbrDao.getAllDesignCbrTests(userId).first().filter { !it.designTest.isSynced }.forEach {
            val data = Json.encodeToJsonElement(DesignCbrTestWithDetails.serializer(), it)
            if (syncReportData(it.designTest.designTestId, userId, it.designTest.boreholeId, "CBR_TEST", data)) {
                cbrDao.saveDesignTest(it.designTest.copy(isSynced = true))
            }
        }

        // Specific Gravity
        specificGravityDao.getAllSpecificGravityTestsWithDetails(userId).first().filter { !it.test.isSynced }.forEach {
            val data = Json.encodeToJsonElement(SpecificGravityTestWithDetails.serializer(), it)
            if (syncReportData(it.test.testId, userId, it.test.boreholeId, "SPECIFIC_GRAVITY", data)) {
                specificGravityDao.saveTest(it.test.copy(isSynced = true))
            }
        }

        // Sand Cone
        sandConeDao.getAllSandConeTests(userId).first().filter { !it.isSynced }.forEach {
            val data = Json.encodeToJsonElement(SandConeTest.serializer(), it)
            if (syncReportData(it.testId, userId, it.boreholeId, "FIELD_DENSITY", data)) {
                sandConeDao.saveTest(it.copy(isSynced = true))
            }
        }

        // Hydrometer
        hydrometerDao.getAllHydrometerTestsWithDetails(userId).first().filter { !it.test.isSynced }.forEach {
            val data = Json.encodeToJsonElement(HydrometerTestDetails.serializer(), it)
            if (syncReportData(it.test.testId, userId, it.test.boreholeId, "HYDROMETER", data)) {
                hydrometerDao.insertTest(it.test.copy(isSynced = true))
            }
        }

        // Unconfined
        unconfinedTestDao.getAllUnconfinedTestsWithDetails(userId).first().filter { !it.test.isSynced }.forEach {
            val data = Json.encodeToJsonElement(UnconfinedTestWithDetails.serializer(), it)
            if (syncReportData(it.test.testId, userId, it.test.boreholeId, "UNCONFINED_TEST", data)) {
                unconfinedTestDao.insertTest(it.test.copy(isSynced = true))
            }
        }

        // Direct Shear
        directShearDao.getAllDirectShearTestsWithDetails(userId).first().filter { !it.test.isSynced }.forEach {
            val data = Json.encodeToJsonElement(DirectShearTestWithDetails.serializer(), it)
            if (syncReportData(it.test.testId, userId, it.test.boreholeId, "DIRECT_SHEAR", data)) {
                directShearDao.insertTest(it.test.copy(isSynced = true))
            }
        }

        // Triaxial
        triaxialTestDao.getAllTriaxialTestsWithDetails(userId).first().filter { !it.test.isSynced }.forEach {
            val data = Json.encodeToJsonElement(TriaxialTestWithDetails.serializer(), it)
            if (syncReportData(it.test.testId, userId, it.test.boreholeId, "TRIAXIAL_TEST", data)) {
                triaxialTestDao.insertTest(it.test.copy(isSynced = true))
            }
        }

        // Consolidation
        consolidationTestDao.getAllConsolidationTestsWithDetails(userId).first().filter { !it.test.isSynced }.forEach {
            val data = Json.encodeToJsonElement(ConsolidationTestWithDetails.serializer(), it)
            if (syncReportData(it.test.testId, userId, it.test.boreholeId, "CONSOLIDATION_TEST", data)) {
                consolidationTestDao.insertTest(it.test.copy(isSynced = true))
            }
        }

        // Permeability
        permeabilityDao.getAllPermeabilityTestsWithDetails(userId).first().filter { !it.test.isSynced }.forEach {
            val data = Json.encodeToJsonElement(PermeabilityTestWithDetails.serializer(), it)
            if (syncReportData(it.test.testId, userId, it.test.boreholeId, "PERMEABILITY", data)) {
                permeabilityDao.insertTest(it.test.copy(isSynced = true))
            }
        }

        // Oversize Correction
        oversizeCorrectionDao.getAllOversizeCorrectionTestsWithDetails(userId).first().filter { !it.test.isSynced }.forEach {
            val data = Json.encodeToJsonElement(OversizeCorrectionTestWithDetails.serializer(), it)
            if (syncReportData(it.test.testId, userId, it.test.boreholeId, "OVERSIZE_CORRECTION", data)) {
                oversizeCorrectionDao.saveTest(it.test.copy(isSynced = true))
            }
        }

        // LA Abrasion
        laAbrasionDao.getAllLaAbrasionTestsWithDetails(userId).first().filter { !it.isSynced }.forEach {
            val data = Json.encodeToJsonElement(LaAbrasionTest.serializer(), it)
            if (syncReportData(it.testId, userId, it.boreholeId, "LA_ABRASION_TEST", data)) {
                laAbrasionDao.saveTest(it.copy(isSynced = true))
            }
        }

        // Particle Shape
        particleShapeDao.getAllParticleShapeTestsWithDetails(userId).first().filter { !it.isSynced }.forEach {
            val data = Json.encodeToJsonElement(ParticleShapeTest.serializer(), it)
            if (syncReportData(it.testId, userId, it.boreholeId, "PARTICLE_SHAPE_TEST", data)) {
                particleShapeDao.saveTest(it.copy(isSynced = true))
            }
        }

        // Soundness
        soundnessDao.getAllSoundnessTestsWithDetails(userId).first().filter { !it.test.isSynced }.forEach {
            val data = Json.encodeToJsonElement(SoundnessTestWithDetails.serializer(), it)
            if (syncReportData(it.test.testId, userId, it.test.boreholeId, "SOUNDNESS_TEST", data)) {
                soundnessDao.saveTest(it.test.copy(isSynced = true))
            }
        }

        // Clay Lumps
        clayLumpsDao.getAllClayLumpsTestsWithDetails(userId).first().filter { !it.test.isSynced }.forEach {
            val data = Json.encodeToJsonElement(ClayLumpsTestWithDetails.serializer(), it)
            if (syncReportData(it.test.testId, userId, it.test.boreholeId, "CLAY_LUMPS_TEST", data)) {
                clayLumpsDao.saveTest(it.test.copy(isSynced = true))
            }
        }

        // Sand Equivalent
        sandEquivalentDao.getAllSandEquivalentTestsWithDetails(userId).first().filter { !it.test.isSynced }.forEach {
            val data = Json.encodeToJsonElement(SandEquivalentTestWithDetails.serializer(), it)
            if (syncReportData(it.test.testId, userId, it.test.boreholeId, "SAND_EQUIVALENT_TEST", data)) {
                sandEquivalentDao.saveTest(it.test.copy(isSynced = true))
            }
        }

        // DCP
        dcpDao.getAllDcpTestsWithDetails(userId).first().filter { !it.test.isSynced }.forEach {
            val data = Json.encodeToJsonElement(DcpTestWithDetails.serializer(), it)
            if (syncReportData(it.test.testId, userId, it.test.boreholeId, "DCP", data)) {
                dcpDao.insertTest(it.test.copy(isSynced = true))
            }
        }

        // Relative Density
        relativeDensityDao.getTestsForBorehole("%", userId).first().filter { !it.isSynced }.forEach { test ->
            val data = Json.encodeToJsonElement(RelativeDensityTest.serializer(), test)
            if (syncReportData(test.testId, userId, test.boreholeId, "RELATIVE_DENSITY", data)) {
                relativeDensityDao.saveTest(test.copy(isSynced = true))
            }
        }
        
        // Unit Weight (Standard)
        aggregateReportDao.getAllUnitWeightTestsWithDetails(userId).first().filter { !it.test.isSynced }.forEach {
            val data = Json.encodeToJsonElement(UnitWeightTestWithDetails.serializer(), it)
            if (syncReportData(it.test.testId, userId, it.test.boreholeId, "AGGREGATE_UNIT_WEIGHT", data)) {
                aggregateReportDao.saveUnitWeightTest(it.test.copy(isSynced = true))
            }
        }

        // Material Strength
        materialStrengthDao.getAllMaterialStrengthTestsWithDetails(userId).first().filter { !it.test.isSynced }.forEach {
            val data = Json.encodeToJsonElement(MaterialStrengthTestWithDetails.serializer(), it)
            if (syncReportData(it.test.testId, userId, it.test.boreholeId, "MATERIAL_STRENGTH", data)) {
                materialStrengthDao.insertTest(it.test.copy(isSynced = true))
            }
        }

        // Resilient Modulus
        resilientModulusDao.getAllResilientModulusTestsWithDetails(userId).first().filter { !it.test.isSynced }.forEach {
            val data = Json.encodeToJsonElement(ResilientModulusTestWithDetails.serializer(), it)
            if (syncReportData(it.test.testId, userId, it.test.boreholeId, "RESILIENT_MODULUS", data)) {
                resilientModulusDao.insertTest(it.test.copy(isSynced = true))
            }
        }

        // FWD
        fwdDao.getAllFwdTestsWithDetails(userId).first().filter { !it.test.isSynced }.forEach {
            val data = Json.encodeToJsonElement(FwdTestWithDetails.serializer(), it)
            if (syncReportData(it.test.testId, userId, it.test.boreholeId, "FWD", data)) {
                fwdDao.insertTest(it.test.copy(isSynced = true))
            }
        }
    }

    private suspend fun syncReportData(testId: String, userId: String, bhId: String?, type: String, data: JsonElement): Boolean {
        val payload = buildJsonObject {
            put("testId", testId)
            put("userId", userId)
            if (bhId != null) put("boreholeId", bhId) else put("boreholeId", JsonNull)
            put("testType", type)
            put("data", data)
            put("updatedAt", System.currentTimeMillis())
        }
        return syncManager.upsertReportPayload(payload).isSuccess
    }
}
