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
    private val syncManager: FirestoreSyncManager
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        val userId = userManager.userId ?: return Result.failure()

        try {
            // 1. Sync Projects
            projectDao.getAllProjects(userId).first().filter { !it.isSynced }.forEach { project ->
                if (syncManager.syncDocument("users/$userId/projects", project.id, project).isSuccess) {
                    projectDao.insertProject(project.copy(isSynced = true))
                }
            }

            // 2. Sync Boreholes
            projectDao.getAllBoreholes(userId).first().filter { !it.isSynced }.forEach { borehole ->
                if (syncManager.syncDocument("users/$userId/boreholes", borehole.boreholeId, borehole).isSuccess) {
                    projectDao.insertBorehole(borehole.copy(isSynced = true))
                }
            }

            // 3. Sync Laboratory Tests (Details)
            syncLaboratoryTests(userId)

            // 4. Sync Report Summaries (Last, so they point to synced data)
            reportSummaryDao.getAllRecentSummaries(userId).first().filter { !it.isSynced }.forEach { summary ->
                if (syncManager.syncDocument("users/$userId/report_summaries", summary.reportId, summary).isSuccess) {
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
            if (syncManager.syncDocument("users/$userId/reports", it.test.testId, it).isSuccess) {
                atterbergDao.insertTest(it.test.copy(isSynced = true))
            }
        }
        
        // Sieve
        sieveDao.getAllSieveTestsWithDetails(userId).first().filter { !it.test.isSynced }.forEach {
            if (syncManager.syncDocument("users/$userId/reports", it.test.testId, it).isSuccess) {
                sieveDao.insertTest(it.test.copy(isSynced = true))
            }
        }

        // Proctor
        proctorDao.getAllProctorTestsWithDetails(userId).first().filter { !it.test.isSynced }.forEach {
            if (syncManager.syncDocument("users/$userId/reports", it.test.testId, it).isSuccess) {
                proctorDao.insertTest(it.test.copy(isSynced = true))
            }
        }

        // CBR (Single)
        cbrDao.getAllCbrTestsWithDetails(userId).first().filter { !it.test.isSynced }.forEach {
            if (syncManager.syncDocument("users/$userId/reports", it.test.testId, it).isSuccess) {
                cbrDao.saveTest(it.test.copy(isSynced = true))
            }
        }

        // CBR (Design)
        cbrDao.getAllDesignCbrTests(userId).first().filter { !it.designTest.isSynced }.forEach { test ->
            if (syncManager.syncDocument("users/$userId/reports", test.designTest.designTestId, test).isSuccess) {
                cbrDao.saveDesignTest(test.designTest.copy(isSynced = true))
            }
        }

        // Specific Gravity
        specificGravityDao.getAllSpecificGravityTestsWithDetails(userId).first().filter { !it.test.isSynced }.forEach {
            if (syncManager.syncDocument("users/$userId/reports", it.test.testId, it).isSuccess) {
                specificGravityDao.saveTest(it.test.copy(isSynced = true))
            }
        }

        // Sand Cone
        sandConeDao.getAllSandConeTests(userId).first().filter { !it.isSynced }.forEach {
            if (syncManager.syncDocument("users/$userId/reports", it.testId, it).isSuccess) {
                sandConeDao.saveTest(it.copy(isSynced = true))
            }
        }

        // Hydrometer
        hydrometerDao.getAllHydrometerTestsWithDetails(userId).first().filter { !it.test.isSynced }.forEach {
            if (syncManager.syncDocument("users/$userId/reports", it.test.testId, it).isSuccess) {
                hydrometerDao.insertTest(it.test.copy(isSynced = true))
            }
        }

        // Unconfined
        unconfinedTestDao.getAllUnconfinedTestsWithDetails(userId).first().filter { !it.test.isSynced }.forEach {
            if (syncManager.syncDocument("users/$userId/reports", it.test.testId, it).isSuccess) {
                unconfinedTestDao.insertTest(it.test.copy(isSynced = true))
            }
        }

        // Direct Shear
        directShearDao.getAllDirectShearTestsWithDetails(userId).first().filter { !it.test.isSynced }.forEach {
            if (syncManager.syncDocument("users/$userId/reports", it.test.testId, it).isSuccess) {
                directShearDao.insertTest(it.test.copy(isSynced = true))
            }
        }

        // Triaxial
        triaxialTestDao.getAllTriaxialTestsWithDetails(userId).first().filter { !it.test.isSynced }.forEach {
            if (syncManager.syncDocument("users/$userId/reports", it.test.testId, it).isSuccess) {
                triaxialTestDao.insertTest(it.test.copy(isSynced = true))
            }
        }

        // Consolidation
        consolidationTestDao.getAllConsolidationTestsWithDetails(userId).first().filter { !it.test.isSynced }.forEach {
            if (syncManager.syncDocument("users/$userId/reports", it.test.testId, it).isSuccess) {
                consolidationTestDao.insertTest(it.test.copy(isSynced = true))
            }
        }

        // Permeability
        permeabilityDao.getAllPermeabilityTestsWithDetails(userId).first().filter { !it.test.isSynced }.forEach {
            if (syncManager.syncDocument("users/$userId/reports", it.test.testId, it).isSuccess) {
                permeabilityDao.insertTest(it.test.copy(isSynced = true))
            }
        }

        // Material Strength
        materialStrengthDao.getAllMaterialStrengthTestsWithDetails(userId).first().filter { !it.test.isSynced }.forEach {
            if (syncManager.syncDocument("users/$userId/reports", it.test.testId, it).isSuccess) {
                materialStrengthDao.insertTest(it.test.copy(isSynced = true))
            }
        }

        // Resilient Modulus
        resilientModulusDao.getAllResilientModulusTestsWithDetails(userId).first().filter { !it.test.isSynced }.forEach {
            if (syncManager.syncDocument("users/$userId/reports", it.test.testId, it).isSuccess) {
                resilientModulusDao.insertTest(it.test.copy(isSynced = true))
            }
        }

        // FWD
        fwdDao.getAllFwdTestsWithDetails(userId).first().filter { !it.test.isSynced }.forEach {
            if (syncManager.syncDocument("users/$userId/reports", it.test.testId, it).isSuccess) {
                fwdDao.insertTest(it.test.copy(isSynced = true))
            }
        }

        // Oversize Correction
        oversizeCorrectionDao.getAllOversizeCorrectionTestsWithDetails(userId).first().filter { !it.test.isSynced }.forEach {
            if (syncManager.syncDocument("users/$userId/reports", it.test.testId, it).isSuccess) {
                oversizeCorrectionDao.saveTest(it.test.copy(isSynced = true))
            }
        }

        // LA Abrasion
        laAbrasionDao.getAllLaAbrasionTestsWithDetails(userId).first().filter { !it.isSynced }.forEach {
            if (syncManager.syncDocument("users/$userId/reports", it.testId, it).isSuccess) {
                laAbrasionDao.saveTest(it.copy(isSynced = true))
            }
        }

        // Particle Shape
        particleShapeDao.getAllParticleShapeTestsWithDetails(userId).first().filter { !it.isSynced }.forEach {
            if (syncManager.syncDocument("users/$userId/reports", it.testId, it).isSuccess) {
                particleShapeDao.saveTest(it.copy(isSynced = true))
            }
        }

        // Soundness
        soundnessDao.getAllSoundnessTestsWithDetails(userId).first().filter { !it.test.isSynced }.forEach {
            if (syncManager.syncDocument("users/$userId/reports", it.test.testId, it).isSuccess) {
                soundnessDao.saveTest(it.test.copy(isSynced = true))
            }
        }

        // Clay Lumps
        clayLumpsDao.getAllClayLumpsTestsWithDetails(userId).first().filter { !it.isSynced }.forEach {
            if (syncManager.syncDocument("users/$userId/reports", it.testId, it).isSuccess) {
                clayLumpsDao.saveTest(it.copy(isSynced = true))
            }
        }

        // Sand Equivalent
        sandEquivalentDao.getAllSandEquivalentTestsWithDetails(userId).first().filter { !it.test.isSynced }.forEach {
            if (syncManager.syncDocument("users/$userId/reports", it.test.testId, it).isSuccess) {
                sandEquivalentDao.saveTest(it.test.copy(isSynced = true))
            }
        }

        // DCP
        dcpDao.getAllDcpTestsWithDetails(userId).first().filter { !it.test.isSynced }.forEach {
            if (syncManager.syncDocument("users/$userId/reports", it.test.testId, it).isSuccess) {
                dcpDao.insertTest(it.test.copy(isSynced = true))
            }
        }

        // Relative Density
        relativeDensityDao.getTestsForBorehole("%", userId).first().filter { !it.isSynced }.forEach { test ->
            if (syncManager.syncDocument("users/$userId/reports", test.testId, test).isSuccess) {
                relativeDensityDao.saveTest(test.copy(isSynced = true))
            }
        }
        
        // Unit Weight (Standard)
        aggregateReportDao.getAllUnitWeightTestsWithDetails(userId).first().filter { !it.test.isSynced }.forEach {
            if (syncManager.syncDocument("users/$userId/reports", it.test.testId, it).isSuccess) {
                aggregateReportDao.saveUnitWeightTest(it.test.copy(isSynced = true))
            }
        }
        
        // Unit Weight (Core)
        aggregateReportDao.getAllUnitWeightCoreTests(userId).first().filter { !it.isSynced }.forEach {
            if (syncManager.syncDocument("users/$userId/reports", it.testId, it).isSuccess) {
                aggregateReportDao.saveUnitWeightCoreTest(it.copy(isSynced = true))
            }
        }
    }
}
