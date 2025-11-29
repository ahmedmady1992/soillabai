package com.example.soillab.aggquality.repo

import com.example.soillab.aggquality.*
import com.example.soillab.data.*
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

interface AggregateQualityRepository {
    // LA Abrasion
    fun getLaAbrasionTestsForBorehole(boreholeId: String): Flow<List<LaAbrasionTest>>
    suspend fun getLaAbrasionTest(id: String): LaAbrasionTest?
    suspend fun saveLaAbrasionTest(test: LaAbrasionTest)
    suspend fun deleteLaAbrasionTest(id: String)

    // Particle Shape
    fun getParticleShapeTestsForBorehole(boreholeId: String): Flow<List<ParticleShapeTest>>
    suspend fun getParticleShapeTest(id: String): ParticleShapeTest?
    suspend fun saveParticleShapeTest(test: ParticleShapeTest)
    suspend fun deleteParticleShapeTest(id: String)

    // Clay Lumps
    fun getClayLumpsTestsForBorehole(boreholeId: String): Flow<List<ClayLumpsTest>>
    suspend fun getClayLumpsTest(id: String): ClayLumpsTest?
    suspend fun saveClayLumpsTest(test: ClayLumpsTest)
    suspend fun deleteClayLumpsTest(id: String)
    
    // Sand Equivalent
    fun getSandEquivalentTestsForBorehole(boreholeId: String): Flow<List<SandEquivalentTestWithDetails>>
    suspend fun getSandEquivalentTest(id: String): SandEquivalentTestWithDetails?
    suspend fun saveSandEquivalentTest(test: SandEquivalentTest, readings: List<SandEquivalentReadingEntity>)
    suspend fun deleteSandEquivalentTest(id: String)
    
    // Soundness
    fun getSoundnessTestsForBorehole(boreholeId: String): Flow<List<SoundnessTestWithDetails>>
    suspend fun getSoundnessTest(id: String): SoundnessTestWithDetails?
    suspend fun saveSoundnessTest(test: SoundnessTest, fractions: List<SoundnessFractionEntity>)
    suspend fun deleteSoundnessTest(id: String)
}

@Singleton
class AggregateQualityRepositoryImpl @Inject constructor(
    private val laAbrasionDao: LaAbrasionDao,
    private val particleShapeDao: ParticleShapeDao,
    private val clayLumpsDao: ClayLumpsDao,
    private val sandEquivalentDao: SandEquivalentDao,
    private val soundnessDao: SoundnessDao
) : AggregateQualityRepository {

    // LA Abrasion
    override fun getLaAbrasionTestsForBorehole(boreholeId: String) = laAbrasionDao.getTestsForBorehole(boreholeId)
    override suspend fun getLaAbrasionTest(id: String) = laAbrasionDao.getLaAbrasionTestWithDetails(id)
    override suspend fun saveLaAbrasionTest(test: LaAbrasionTest) = laAbrasionDao.saveTest(test)
    override suspend fun deleteLaAbrasionTest(id: String) = laAbrasionDao.deleteTestById(id)

    // Particle Shape
    override fun getParticleShapeTestsForBorehole(boreholeId: String) = particleShapeDao.getTestsForBorehole(boreholeId)
    override suspend fun getParticleShapeTest(id: String) = particleShapeDao.getParticleShapeTestWithDetails(id)
    override suspend fun saveParticleShapeTest(test: ParticleShapeTest) = particleShapeDao.saveTest(test)
    override suspend fun deleteParticleShapeTest(id: String) = particleShapeDao.deleteTestById(id)

    // Clay Lumps
    override fun getClayLumpsTestsForBorehole(boreholeId: String) = clayLumpsDao.getTestsForBorehole(boreholeId)
    override suspend fun getClayLumpsTest(id: String) = clayLumpsDao.getClayLumpsTestWithDetails(id)
    override suspend fun saveClayLumpsTest(test: ClayLumpsTest) = clayLumpsDao.saveTest(test)
    override suspend fun deleteClayLumpsTest(id: String) = clayLumpsDao.deleteTestById(id)

    // Sand Equivalent
    override fun getSandEquivalentTestsForBorehole(boreholeId: String) = sandEquivalentDao.getTestsForBorehole(boreholeId)
    override suspend fun getSandEquivalentTest(id: String) = sandEquivalentDao.getSandEquivalentTestWithDetails(id)
    override suspend fun saveSandEquivalentTest(test: SandEquivalentTest, readings: List<SandEquivalentReadingEntity>) = sandEquivalentDao.saveCompleteTest(test, readings)
    override suspend fun deleteSandEquivalentTest(id: String) = sandEquivalentDao.deleteTestById(id)

    // Soundness
    override fun getSoundnessTestsForBorehole(boreholeId: String) = soundnessDao.getTestsForBorehole(boreholeId)
    override suspend fun getSoundnessTest(id: String) = soundnessDao.getSoundnessTestWithDetails(id)
    override suspend fun saveSoundnessTest(test: SoundnessTest, fractions: List<SoundnessFractionEntity>) = soundnessDao.saveCompleteTest(test, fractions)
    override suspend fun deleteSoundnessTest(id: String) = soundnessDao.deleteTestById(id)
}