package com.example.soillab.aggquality.repo

import com.example.soillab.aggquality.*
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

import com.example.soillab.data.LaAbrasionDao
import com.example.soillab.data.SoundnessDao
import com.example.soillab.data.ClayLumpsDao
import com.example.soillab.data.SandEquivalentDao
import com.example.soillab.data.ParticleShapeDao

/**
 * هذا Repository مجمع لجميع اختبارات جودة الركام (Aggregate Quality)
 * لأنها تقع جميعاً في نفس الـ Package وتعتبر وحدة منطقية واحدة.
 * يشمل: LA Abrasion, Soundness, Clay Lumps, Sand Equivalent, Particle Shape.
 */
interface AggQualityRepository {
    // LA Abrasion
    fun getLaAbrasionReports(boreholeId: String): Flow<List<LAAbrasionReport>>
    suspend fun getLaAbrasionReport(id: String): LAAbrasionReport?
    suspend fun saveLaAbrasionReport(report: LAAbrasionReport)
    suspend fun deleteLaAbrasionReport(id: String)

    // Soundness
    fun getSoundnessReports(boreholeId: String): Flow<List<SoundnessReport>>
    suspend fun getSoundnessReport(id: String): SoundnessReport?
    suspend fun saveSoundnessReport(report: SoundnessReport)
    suspend fun deleteSoundnessReport(id: String)

    // Clay Lumps
    fun getClayLumpsReports(boreholeId: String): Flow<List<ClayLumpsReport>>
    suspend fun getClayLumpsReport(id: String): ClayLumpsReport?
    suspend fun saveClayLumpsReport(report: ClayLumpsReport)
    suspend fun deleteClayLumpsReport(id: String)

    // Sand Equivalent
    fun getSandEquivalentReports(boreholeId: String): Flow<List<SandEquivalentReport>>
    suspend fun getSandEquivalentReport(id: String): SandEquivalentReport?
    suspend fun saveSandEquivalentReport(report: SandEquivalentReport)
    suspend fun deleteSandEquivalentReport(id: String)

    // Particle Shape
    fun getParticleShapeReports(boreholeId: String): Flow<List<ParticleShapeReport>>
    suspend fun getParticleShapeReport(id: String): ParticleShapeReport?
    suspend fun saveParticleShapeReport(report: ParticleShapeReport)
    suspend fun deleteParticleShapeReport(id: String)
}

class AggQualityRepositoryImpl @Inject constructor(
    private val laAbrasionDao: LaAbrasionDao,
    private val soundnessDao: SoundnessDao,
    private val clayLumpsDao: ClayLumpsDao,
    private val sandEquivalentDao: SandEquivalentDao,
    private val particleShapeDao: ParticleShapeDao
) : AggQualityRepository {

    // --- LA Abrasion ---
    override fun getLaAbrasionReports(boreholeId: String): Flow<List<LAAbrasionReport>> = laAbrasionDao.getLaAbrasionReportsForBorehole(boreholeId)
    override suspend fun getLaAbrasionReport(id: String): LAAbrasionReport? = laAbrasionDao.getLAAbrasionReport(id)
    override suspend fun saveLaAbrasionReport(report: LAAbrasionReport) = laAbrasionDao.insertLAAbrasionReport(report)
    override suspend fun deleteLaAbrasionReport(id: String) {
        laAbrasionDao.getLAAbrasionReport(id)?.let { laAbrasionDao.deleteLAAbrasionReport(it) }
    }

    // --- Soundness ---
    override fun getSoundnessReports(boreholeId: String): Flow<List<SoundnessReport>> = soundnessDao.getSoundnessReportsForBorehole(boreholeId)
    override suspend fun getSoundnessReport(id: String): SoundnessReport? = soundnessDao.getSoundnessReport(id)
    override suspend fun saveSoundnessReport(report: SoundnessReport) = soundnessDao.insertSoundnessReport(report)
    override suspend fun deleteSoundnessReport(id: String) {
        soundnessDao.getSoundnessReport(id)?.let { soundnessDao.deleteSoundnessReport(it) }
    }

    // --- Clay Lumps ---
    override fun getClayLumpsReports(boreholeId: String): Flow<List<ClayLumpsReport>> = clayLumpsDao.getClayLumpsReportsForBorehole(boreholeId)
    override suspend fun getClayLumpsReport(id: String): ClayLumpsReport? = clayLumpsDao.getClayLumpsReport(id)
    override suspend fun saveClayLumpsReport(report: ClayLumpsReport) = clayLumpsDao.insertClayLumpsReport(report)
    override suspend fun deleteClayLumpsReport(id: String) {
        clayLumpsDao.getClayLumpsReport(id)?.let { clayLumpsDao.deleteClayLumpsReport(it) }
    }

    // --- Sand Equivalent ---
    override fun getSandEquivalentReports(boreholeId: String): Flow<List<SandEquivalentReport>> = sandEquivalentDao.getSandEquivalentReportsForBorehole(boreholeId)
    override suspend fun getSandEquivalentReport(id: String): SandEquivalentReport? = sandEquivalentDao.getSandEquivalentReport(id)
    override suspend fun saveSandEquivalentReport(report: SandEquivalentReport) = sandEquivalentDao.insertSandEquivalentReport(report)
    override suspend fun deleteSandEquivalentReport(id: String) {
        sandEquivalentDao.getSandEquivalentReport(id)?.let { sandEquivalentDao.deleteSandEquivalentReport(it) }
    }

    // --- Particle Shape ---
    override fun getParticleShapeReports(boreholeId: String): Flow<List<ParticleShapeReport>> = particleShapeDao.getParticleShapeReportsForBorehole(boreholeId)
    override suspend fun getParticleShapeReport(id: String): ParticleShapeReport? = particleShapeDao.getParticleShapeReport(id)
    override suspend fun saveParticleShapeReport(report: ParticleShapeReport) = particleShapeDao.insertParticleShapeReport(report)
    override suspend fun deleteParticleShapeReport(id: String) {
        particleShapeDao.getParticleShapeReport(id)?.let { particleShapeDao.deleteParticleShapeReport(it) }
    }
}
