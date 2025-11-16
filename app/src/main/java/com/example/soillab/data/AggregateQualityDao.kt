package com.example.soillab.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow
import com.example.soillab.aggquality.*
import com.example.soillab.aggregate.AggregateSgReport
import com.example.soillab.aggregate.UnitWeightReport
import com.example.soillab.correction.OversizeCorrectionReport

// تجميع لاختبارات جودة الركام (يمكنك فصل كل Interface في ملف خاص إذا أردت)

@Dao
interface AggregateSgDao {
    // --- Aggregate SG ---
    @Query("SELECT * FROM aggregate_sg_reports WHERE boreholeId = :boreholeId")
    fun getAggregateSgReportsForBorehole(boreholeId: String): Flow<List<AggregateSgReport>>

    @Query("SELECT * FROM aggregate_sg_reports ORDER BY testDate DESC")
    fun getAllAggregateSgReports(): Flow<List<AggregateSgReport>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAggregateSgReport(report: AggregateSgReport)

    @Delete
    suspend fun deleteAggregateSgReport(report: AggregateSgReport)

    @Query("DELETE FROM aggregate_sg_reports WHERE id = :id")
    suspend fun deleteAggregateSgReportById(id: String)

    @Query("SELECT * FROM aggregate_sg_reports WHERE id = :reportId")
    suspend fun getAggregateSgReportById(reportId: String): AggregateSgReport?
}

@Dao
interface UnitWeightDao {
    // --- Unit Weight ---
    @Query("SELECT * FROM unit_weight_reports WHERE boreholeId = :boreholeId")
    fun getUnitWeightReportsForBorehole(boreholeId: String): Flow<List<UnitWeightReport>>

    @Query("SELECT * FROM unit_weight_reports ORDER BY testDate DESC")
    fun getAllUnitWeightReports(): Flow<List<UnitWeightReport>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUnitWeightReport(report: UnitWeightReport)

    @Delete
    suspend fun deleteUnitWeightReport(report: UnitWeightReport)

    @Query("DELETE FROM unit_weight_reports WHERE id = :id")
    suspend fun deleteUnitWeightReportById(id: String)

    @Query("SELECT * FROM unit_weight_reports WHERE id = :reportId")
    suspend fun getUnitWeightReportById(reportId: String): UnitWeightReport?
}

@Dao
interface ClayLumpsDao {
    // --- Clay Lumps ---
    @Query("SELECT * FROM clay_lumps_reports WHERE boreholeId = :boreholeId")
    fun getClayLumpsReportsForBorehole(boreholeId: String): Flow<List<ClayLumpsReport>>

    @Query("SELECT * FROM clay_lumps_reports ORDER BY testDate DESC")
    fun getAllClayLumpsReports(): Flow<List<ClayLumpsReport>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClayLumpsReport(report: ClayLumpsReport)

    @Delete
    suspend fun deleteClayLumpsReport(report: ClayLumpsReport)

    @Query("DELETE FROM clay_lumps_reports WHERE id = :id")
    suspend fun deleteClayLumpsReportById(id: String)

    @Query("SELECT * FROM clay_lumps_reports WHERE id = :reportId")
    suspend fun getClayLumpsReport(reportId: String): ClayLumpsReport?
}

@Dao
interface LAAbrasionDao {
    // --- LA Abrasion ---
    @Query("SELECT * FROM la_abrasion_reports WHERE boreholeId = :boreholeId")
    fun getLaAbrasionReportsForBorehole(boreholeId: String): Flow<List<LAAbrasionReport>>

    @Query("SELECT * FROM la_abrasion_reports ORDER BY testDate DESC")
    fun getAllLAAbrasionReports(): Flow<List<LAAbrasionReport>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLAAbrasionReport(report: LAAbrasionReport)

    @Delete
    suspend fun deleteLAAbrasionReport(report: LAAbrasionReport)

    @Query("DELETE FROM la_abrasion_reports WHERE id = :id")
    suspend fun deleteLAAbrasionReportById(id: String)

    @Query("SELECT * FROM la_abrasion_reports WHERE id = :reportId")
    suspend fun getLAAbrasionReport(reportId: String): LAAbrasionReport?
}

@Dao
interface ParticleShapeDao {
    // --- Particle Shape ---
    @Query("SELECT * FROM particle_shape_reports WHERE boreholeId = :boreholeId")
    fun getParticleShapeReportsForBorehole(boreholeId: String): Flow<List<ParticleShapeReport>>

    @Query("SELECT * FROM particle_shape_reports ORDER BY testDate DESC")
    fun getAllParticleShapeReports(): Flow<List<ParticleShapeReport>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertParticleShapeReport(report: ParticleShapeReport)

    @Delete
    suspend fun deleteParticleShapeReport(report: ParticleShapeReport)

    @Query("DELETE FROM particle_shape_reports WHERE id = :id")
    suspend fun deleteParticleShapeReportById(id: String)

    @Query("SELECT * FROM particle_shape_reports WHERE id = :reportId")
    suspend fun getParticleShapeReport(reportId: String): ParticleShapeReport?
}

@Dao
interface SandEquivalentDao {
    // --- Sand Equivalent ---
    @Query("SELECT * FROM sand_equivalent_reports WHERE boreholeId = :boreholeId")
    fun getSandEquivalentReportsForBorehole(boreholeId: String): Flow<List<SandEquivalentReport>>

    @Query("SELECT * FROM sand_equivalent_reports ORDER BY testDate DESC")
    fun getAllSandEquivalentReports(): Flow<List<SandEquivalentReport>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSandEquivalentReport(report: SandEquivalentReport)

    @Delete
    suspend fun deleteSandEquivalentReport(report: SandEquivalentReport)

    @Query("DELETE FROM sand_equivalent_reports WHERE id = :id")
    suspend fun deleteSandEquivalentReportById(id: String)

    @Query("SELECT * FROM sand_equivalent_reports WHERE id = :reportId")
    suspend fun getSandEquivalentReport(reportId: String): SandEquivalentReport?
}

@Dao
interface SoundnessDao {
    // --- Soundness ---
    @Query("SELECT * FROM soundness_reports WHERE boreholeId = :boreholeId")
    fun getSoundnessReportsForBorehole(boreholeId: String): Flow<List<SoundnessReport>>

    @Query("SELECT * FROM soundness_reports ORDER BY testDate DESC")
    fun getAllSoundnessReports(): Flow<List<SoundnessReport>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSoundnessReport(report: SoundnessReport)

    @Delete
    suspend fun deleteSoundnessReport(report: SoundnessReport)

    @Query("DELETE FROM soundness_reports WHERE id = :id")
    suspend fun deleteSoundnessReportById(id: String)

    @Query("SELECT * FROM soundness_reports WHERE id = :reportId")
    suspend fun getSoundnessReport(reportId: String): SoundnessReport?
}

@Dao
interface OversizeCorrectionDao {
    // --- Oversize Correction ---
    @Query("SELECT * FROM oversize_correction_reports WHERE boreholeId = :boreholeId")
    fun getOversizeCorrectionReportsForBorehole(boreholeId: String): Flow<List<OversizeCorrectionReport>>

    @Query("SELECT * FROM oversize_correction_reports ORDER BY testDate DESC")
    fun getAllOversizeCorrectionReports(): Flow<List<OversizeCorrectionReport>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOversizeCorrectionReport(report: OversizeCorrectionReport)

    @Delete
    suspend fun deleteOversizeCorrectionReport(report: OversizeCorrectionReport)

    @Query("DELETE FROM oversize_correction_reports WHERE id = :id")
    suspend fun deleteOversizeCorrectionReportById(id: String)

    @Query("SELECT * FROM oversize_correction_reports WHERE id = :reportId")
    suspend fun getOversizeCorrectionReport(reportId: String): OversizeCorrectionReport?
}