package com.example.soillab.cbr.repo

import android.util.Log
import com.example.soillab.cbr.*
import com.example.soillab.data.CbrDao
import com.example.soillab.sync.FirestoreSyncManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

interface CbrRepository {
    // Single Test
    fun getTestWithDetails(id: String, userId: String): Flow<CbrTestWithDetails?>
    suspend fun saveCbrTest(test: CbrTestWithDetails)
    suspend fun deleteTest(testId: String, userId: String)

    // Design Test
    suspend fun saveDesignTest(designTest: DesignCbrTest, specimens: List<CbrSpecimenWithPoints>)
    suspend fun getDesignTestById(id: String, userId: String): DesignCbrTestWithDetails?
}

@Singleton
class CbrRepositoryImpl @Inject constructor(
    private val cbrDao: CbrDao,
    private val syncManager: FirestoreSyncManager
) : CbrRepository {

    private val repositoryScope = CoroutineScope(Dispatchers.IO)

    override fun getTestWithDetails(id: String, userId: String): Flow<CbrTestWithDetails?> =
        cbrDao.getCbrTestWithDetailsFlow(id, userId)

    override suspend fun saveCbrTest(test: CbrTestWithDetails) {
        // 1. Save Locally
        cbrDao.saveCompleteTest(test.test, test.points, test.result)
        
        // 2. Sync to Cloud
        repositoryScope.launch {
            try {
                val details = cbrDao.getCbrTestById(test.test.testId, test.test.userId)
                if (details != null) {
                    val path = "users/${test.test.userId}/reports"
                    syncManager.syncDocument(path, test.test.testId, details)
                }
            } catch (e: Exception) {
                Log.w("CbrRepo", "Cloud sync failed for test: ${test.test.testId}", e)
            }
        }
    }

    override suspend fun deleteTest(testId: String, userId: String) {
        // 1. Delete Locally
        cbrDao.deleteTestById(testId, userId)
        
        // 2. Delete from Cloud
        repositoryScope.launch {
            try {
                val path = "users/$userId/reports"
                syncManager.deleteDocument(path, testId)
            } catch (e: Exception) {
                Log.w("CbrRepo", "Cloud delete failed for test: $testId", e)
            }
        }
    }

    override suspend fun saveDesignTest(
        designTest: DesignCbrTest,
        specimens: List<CbrSpecimenWithPoints>
    ) {
        // 1. Save Locally
        cbrDao.saveCompleteDesignTest(designTest, specimens)
        
        // 2. Sync to Cloud
        repositoryScope.launch {
            try {
                val details = cbrDao.getDesignTestWithDetails(designTest.designTestId, designTest.userId)
                if (details != null) {
                    val path = "users/${designTest.userId}/reports"
                    syncManager.syncDocument(path, designTest.designTestId, details)
                }
            } catch (e: Exception) {
                Log.w("CbrRepo", "Cloud sync failed for design test: ${designTest.designTestId}", e)
            }
        }
    }

    override suspend fun getDesignTestById(id: String, userId: String): DesignCbrTestWithDetails? {
        return cbrDao.getDesignTestWithDetails(id, userId)
    }
}
