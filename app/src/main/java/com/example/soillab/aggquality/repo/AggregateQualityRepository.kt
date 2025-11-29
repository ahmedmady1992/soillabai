package com.example.soillab.aggquality.repo

import com.example.soillab.aggquality.*
import com.example.soillab.data.ReportDao
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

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
    private val reportDao: ReportDao
) : AggQualityRepository {

    // --- LA Abrasion ---
    override fun getLaAbrasionReports(boreholeId: String) = reportDao.getLaAbrasionReportsForBorehole(boreholeId)
    override suspend fun getLaAbrasionReport(id: String) = reportDao.getLAAbrasionReport(id)
    override suspend fun saveLaAbrasionReport(report: LAAbrasionReport) = reportDao.insertLAAbrasionReport(report)
    override suspend fun deleteLaAbrasionReport(id: String) {
        reportDao.getLAAbrasionReport(id)?.let { reportDao.deleteLAAbrasionReport(it) }
    }

    // --- Soundness ---
    override fun getSoundnessReports(boreholeId: String) = reportDao.getSoundnessReportsForBorehole(boreholeId)
    override suspend fun getSoundnessReport(id: String) = reportDao.getSoundnessReport(id)
    override suspend fun saveSoundnessReport(report: SoundnessReport) = reportDao.insertSoundnessReport(report)
    override suspend fun deleteSoundnessReport(id: String) {
        reportDao.getSoundnessReport(id)?.let { reportDao.deleteSoundnessReport(it) }
    }

    // --- Clay Lumps ---
    override fun getClayLumpsReports(boreholeId: String) = reportDao.getClayLumpsReportsForBorehole(boreholeId)
    override suspend fun getClayLumpsReport(id: String) = reportDao.getClayLumpsReport(id)
    override suspend fun saveClayLumpsReport(report: ClayLumpsReport) = reportDao.insertClayLumpsReport(report)
    override suspend fun deleteClayLumpsReport(id: String) {
        reportDao.getClayLumpsReport(id)?.let { reportDao.deleteClayLumpsReport(it) }
    }

    // --- Sand Equivalent ---
    override fun getSandEquivalentReports(boreholeId: String) = reportDao.getSandEquivalentReportsForBorehole(boreholeId)
    override suspend fun getSandEquivalentReport(id: String) = reportDao.getSandEquivalentReport(id)
    override suspend fun saveSandEquivalentReport(report: SandEquivalentReport) = reportDao.insertSandEquivalentReport(report)
    override suspend fun deleteSandEquivalentReport(id: String) {
        reportDao.getSandEquivalentReport(id)?.let { reportDao.deleteSandEquivalentReport(it) }
    }

    // --- Particle Shape ---
    override fun getParticleShapeReports(boreholeId: String) = reportDao.getParticleShapeReportsForBorehole(boreholeId)
    override suspend fun getParticleShapeReport(id: String) = reportDao.getParticleShapeReport(id)
    override suspend fun saveParticleShapeReport(report: ParticleShapeReport) = reportDao.insertParticleShapeReport(report)
    override suspend fun deleteParticleShapeReport(id: String) {
        reportDao.getParticleShapeReport(id)?.let { reportDao.deleteParticleShapeReport(it) }
    }
}