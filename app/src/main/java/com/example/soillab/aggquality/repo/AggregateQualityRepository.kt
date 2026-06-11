package com.example.soillab.aggquality.repo

import android.util.Log
import com.example.soillab.aggquality.*
import com.example.soillab.data.*
import com.example.soillab.sync.FirestoreSyncManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

interface AggregateQualityRepository {
    // LA Abrasion
    fun getLaAbrasionTestsForBorehole(boreholeId: String, userId: String): Flow<List<LaAbrasionTest>>
    suspend fun getLaAbrasionTest(id: String, userId: String): LaAbrasionTest?
    suspend fun saveLaAbrasionTest(test: LaAbrasionTest)
    suspend fun deleteLaAbrasionTest(id: String, userId: String)

    // Particle Shape
    fun getParticleShapeTestsForBorehole(boreholeId: String, userId: String): Flow<List<ParticleShapeTest>>
    suspend fun getParticleShapeTest(id: String, userId: String): ParticleShapeTest?
    suspend fun saveParticleShapeTest(test: ParticleShapeTest)
    suspend fun deleteParticleShapeTest(id: String, userId: String)

    // Clay Lumps
    fun getClayLumpsTestsForBorehole(boreholeId: String, userId: String): Flow<List<ClayLumpsTestWithDetails>>
    suspend fun getClayLumpsTest(id: String, userId: String): ClayLumpsTestWithDetails?
    suspend fun saveClayLumpsTest(test: ClayLumpsTest, fractions: List<ClayLumpsFractionEntity>)
    suspend fun deleteClayLumpsTest(id: String, userId: String)
    
    // Sand Equivalent
    fun getSandEquivalentTestsForBorehole(boreholeId: String, userId: String): Flow<List<SandEquivalentTestWithDetails>>
    suspend fun getSandEquivalentTest(id: String, userId: String): SandEquivalentTestWithDetails?
    suspend fun saveSandEquivalentTest(test: SandEquivalentTest, readings: List<SandEquivalentReadingEntity>)
    suspend fun deleteSandEquivalentTest(id: String, userId: String)
    
    // Soundness
    fun getSoundnessTestsForBorehole(boreholeId: String, userId: String): Flow<List<SoundnessTestWithDetails>>
    suspend fun getSoundnessTest(id: String, userId: String): SoundnessTestWithDetails?
    suspend fun saveSoundnessTest(test: SoundnessTest, fractions: List<SoundnessFractionEntity>)
    suspend fun deleteSoundnessTest(id: String, userId: String)
}

@Singleton
class AggregateQualityRepositoryImpl @Inject constructor(
    private val laAbrasionDao: LaAbrasionDao,
    private val particleShapeDao: ParticleShapeDao,
    private val clayLumpsDao: ClayLumpsDao,
    private val sandEquivalentDao: SandEquivalentDao,
    private val soundnessDao: SoundnessDao,
    private val syncManager: FirestoreSyncManager
) : AggregateQualityRepository {

    private val repositoryScope = CoroutineScope(Dispatchers.IO)

    // LA Abrasion
    override fun getLaAbrasionTestsForBorehole(boreholeId: String, userId: String) = laAbrasionDao.getTestsForBorehole(boreholeId, userId)
    override suspend fun getLaAbrasionTest(id: String, userId: String) = laAbrasionDao.getLaAbrasionTestWithDetails(id, userId)
    override suspend fun saveLaAbrasionTest(test: LaAbrasionTest) {
        // 1. Save Locally
        laAbrasionDao.saveTest(test)
        
        // 2. Sync to Cloud
        repositoryScope.launch {
            try {
                val details = laAbrasionDao.getLaAbrasionTestWithDetails(test.testId, test.userId)
                if (details != null) {
                    val path = "users/${test.userId}/reports"
                    syncManager.syncDocument(path, test.testId, details)
                }
            } catch (e: Exception) {
                Log.w("AggQualityRepo", "LA Abrasion sync failed: ${test.testId}", e)
            }
        }
    }
    override suspend fun deleteLaAbrasionTest(id: String, userId: String) {
        laAbrasionDao.deleteTestById(id, userId)
        repositoryScope.launch {
            syncManager.deleteDocument("users/$userId/reports", id)
        }
    }

    // Particle Shape
    override fun getParticleShapeTestsForBorehole(boreholeId: String, userId: String) = particleShapeDao.getTestsForBorehole(boreholeId, userId)
    override suspend fun getParticleShapeTest(id: String, userId: String) = particleShapeDao.getParticleShapeTestWithDetails(id, userId)
    override suspend fun saveParticleShapeTest(test: ParticleShapeTest) {
        // 1. Save Locally
        particleShapeDao.saveTest(test)
        
        // 2. Sync to Cloud
        repositoryScope.launch {
            try {
                val details = particleShapeDao.getParticleShapeTestWithDetails(test.testId, test.userId)
                if (details != null) {
                    val path = "users/${test.userId}/reports"
                    syncManager.syncDocument(path, test.testId, details)
                }
            } catch (e: Exception) {
                Log.w("AggQualityRepo", "Particle Shape sync failed: ${test.testId}", e)
            }
        }
    }
    override suspend fun deleteParticleShapeTest(id: String, userId: String) {
        particleShapeDao.deleteTestById(id, userId)
        repositoryScope.launch {
            syncManager.deleteDocument("users/$userId/reports", id)
        }
    }

    // Clay Lumps
    override fun getClayLumpsTestsForBorehole(boreholeId: String, userId: String) = clayLumpsDao.getTestsForBorehole(boreholeId, userId)
    override suspend fun getClayLumpsTest(id: String, userId: String) = clayLumpsDao.getClayLumpsTestWithDetails(id, userId)
    override suspend fun saveClayLumpsTest(test: ClayLumpsTest, fractions: List<ClayLumpsFractionEntity>) {
        // 1. Save Locally
        clayLumpsDao.saveCompleteTest(test, fractions)
        
        // 2. Sync to Cloud
        repositoryScope.launch {
            try {
                val details = clayLumpsDao.getClayLumpsTestWithDetails(test.testId, test.userId)
                if (details != null) {
                    val path = "users/${test.userId}/reports"
                    syncManager.syncDocument(path, test.testId, details)
                }
            } catch (e: Exception) {
                Log.w("AggQualityRepo", "Clay Lumps sync failed: ${test.testId}", e)
            }
        }
    }
    override suspend fun deleteClayLumpsTest(id: String, userId: String) {
        clayLumpsDao.deleteTestById(id, userId)
        repositoryScope.launch {
            syncManager.deleteDocument("users/$userId/reports", id)
        }
    }

    // Sand Equivalent
    override fun getSandEquivalentTestsForBorehole(boreholeId: String, userId: String) = sandEquivalentDao.getTestsForBorehole(boreholeId, userId)
    override suspend fun getSandEquivalentTest(id: String, userId: String) = sandEquivalentDao.getSandEquivalentTestWithDetails(id, userId)
    override suspend fun saveSandEquivalentTest(test: SandEquivalentTest, readings: List<SandEquivalentReadingEntity>) {
        // 1. Save Locally
        sandEquivalentDao.saveCompleteTest(test, readings)
        
        // 2. Sync to Cloud
        repositoryScope.launch {
            try {
                val details = sandEquivalentDao.getSandEquivalentTestWithDetails(test.testId, test.userId)
                if (details != null) {
                    val path = "users/${test.userId}/reports"
                    syncManager.syncDocument(path, test.testId, details)
                }
            } catch (e: Exception) {
                Log.w("AggQualityRepo", "Sand Equivalent sync failed: ${test.testId}", e)
            }
        }
    }
    override suspend fun deleteSandEquivalentTest(id: String, userId: String) {
        sandEquivalentDao.deleteTestById(id, userId)
        repositoryScope.launch {
            syncManager.deleteDocument("users/$userId/reports", id)
        }
    }

    // Soundness
    override fun getSoundnessTestsForBorehole(boreholeId: String, userId: String) = soundnessDao.getTestsForBorehole(boreholeId, userId)
    override suspend fun getSoundnessTest(id: String, userId: String) = soundnessDao.getSoundnessTestWithDetails(id, userId)
    override suspend fun saveSoundnessTest(test: SoundnessTest, fractions: List<SoundnessFractionEntity>) {
        // 1. Save Locally
        soundnessDao.saveCompleteTest(test, fractions)
        
        // 2. Sync to Cloud
        repositoryScope.launch {
            try {
                val details = soundnessDao.getSoundnessTestWithDetails(test.testId, test.userId)
                if (details != null) {
                    val path = "users/${test.userId}/reports"
                    syncManager.syncDocument(path, test.testId, details)
                }
            } catch (e: Exception) {
                Log.w("AggQualityRepo", "Soundness sync failed: ${test.testId}", e)
            }
        }
    }
    override suspend fun deleteSoundnessTest(id: String, userId: String) {
        soundnessDao.deleteTestById(id, userId)
        repositoryScope.launch {
            syncManager.deleteDocument("users/$userId/reports", id)
        }
    }
}