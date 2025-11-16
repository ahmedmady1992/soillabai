package com.example.soillab.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow
import com.example.soillab.directshear.*
import com.example.soillab.consolidation.ConsolidationTestReport
import com.example.soillab.strength.MaterialStrengthReport
import com.example.soillab.permeability.PermeabilityReport
import com.example.soillab.hydrometer.HydrometerReport
import com.example.soillab.specificgravity.SpecificGravityReport

// تجميع لاختبارات القص والضغط والمواد والهايدروميتر (واجهات منفصلة)

@Dao
interface HydrometerDao {
    // --- Hydrometer ---
    @Query("SELECT * FROM hydrometer_reports WHERE boreholeId = :boreholeId")
    fun getHydrometerReportsForBorehole(boreholeId: String): Flow<List<HydrometerReport>>

    @Query("SELECT * FROM hydrometer_reports ORDER BY testDate DESC")
    fun getAllHydrometerReports(): Flow<List<HydrometerReport>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHydrometerReport(report: HydrometerReport)

    @Delete
    suspend fun deleteHydrometerReport(report: HydrometerReport)

    @Query("DELETE FROM hydrometer_reports WHERE id = :id")
    suspend fun deleteHydrometerReportById(id: String)

    @Query("SELECT * FROM hydrometer_reports WHERE id = :reportId")
    suspend fun getHydrometerReportById(reportId: String?): HydrometerReport?
}

@Dao
interface SpecificGravityDao {
    // --- Specific Gravity ---
    @Query("SELECT * FROM gs_reports WHERE boreholeId = :boreholeId")
    fun getSpecificGravityReportsForBorehole(boreholeId: String): Flow<List<SpecificGravityReport>>

    @Query("SELECT * FROM gs_reports ORDER BY testDate DESC")
    fun getAllSpecificGravityReports(): Flow<List<SpecificGravityReport>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSpecificGravityReport(report: SpecificGravityReport)

    @Delete
    suspend fun deleteSpecificGravityReport(report: SpecificGravityReport)

    @Query("DELETE FROM gs_reports WHERE id = :id")
    suspend fun deleteSpecificGravityReportById(id: String)

    @Query("SELECT * FROM gs_reports WHERE id = :reportId")
    suspend fun getSpecificGravityReport(reportId: String): SpecificGravityReport?
}

@Dao
interface UnconfinedDao {
    // --- Unconfined ---
    @Query("SELECT * FROM unconfined_reports WHERE boreholeId = :boreholeId")
    fun getUnconfinedTestReportsForBorehole(boreholeId: String): Flow<List<UnconfinedTestReport>>

    @Query("SELECT * FROM unconfined_reports ORDER BY testDate DESC")
    fun getAllUnconfinedTestReports(): Flow<List<UnconfinedTestReport>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUnconfinedTestReport(report: UnconfinedTestReport)

    @Delete
    suspend fun deleteUnconfinedTestReport(report: UnconfinedTestReport)

    @Query("DELETE FROM unconfined_reports WHERE id = :id")
    suspend fun deleteUnconfinedReportById(id: String)

    @Query("SELECT * FROM unconfined_reports WHERE id = :reportId")
    suspend fun getUnconfinedTestReport(reportId: String): UnconfinedTestReport?
}

@Dao
interface DirectShearDao {
    // --- Direct Shear ---
    @Query("SELECT * FROM direct_shear_reports WHERE boreholeId = :boreholeId")
    fun getDirectShearReportsForBorehole(boreholeId: String): Flow<List<DirectShearReport>>

    @Query("SELECT * FROM direct_shear_reports ORDER BY testDate DESC")
    fun getAllDirectShearReports(): Flow<List<DirectShearReport>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDirectShearReport(report: DirectShearReport)

    @Delete
    suspend fun deleteDirectShearReport(report: DirectShearReport)

    @Query("DELETE FROM direct_shear_reports WHERE id = :id")
    suspend fun deleteDirectShearReportById(id: String)

    @Query("SELECT * FROM direct_shear_reports WHERE id = :reportId")
    suspend fun getDirectShearReport(reportId: String): DirectShearReport?
}

@Dao
interface TriaxialDao {
    // --- Triaxial ---
    @Query("SELECT * FROM triaxial_reports WHERE boreholeId = :boreholeId")
    fun getTriaxialTestReportsForBorehole(boreholeId: String): Flow<List<TriaxialTestReport>>

    @Query("SELECT * FROM triaxial_reports ORDER BY testDate DESC")
    fun getAllTriaxialTestReports(): Flow<List<TriaxialTestReport>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTriaxialTestReport(report: TriaxialTestReport)

    @Delete
    suspend fun deleteTriaxialTestReport(report: TriaxialTestReport)

    @Query("DELETE FROM triaxial_reports WHERE id = :id")
    suspend fun deleteTriaxialReportById(id: String)

    @Query("SELECT * FROM triaxial_reports WHERE id = :reportId")
    suspend fun getTriaxialTestReport(reportId: String): TriaxialTestReport?
}

@Dao
interface ConsolidationDao {
    // --- Consolidation ---
    @Query("SELECT * FROM consolidation_reports WHERE boreholeId = :boreholeId")
    fun getConsolidationTestReportsForBorehole(boreholeId: String): Flow<List<ConsolidationTestReport>>

    @Query("SELECT * FROM consolidation_reports ORDER BY testDate DESC")
    fun getAllConsolidationTestReports(): Flow<List<ConsolidationTestReport>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConsolidationTestReport(report: ConsolidationTestReport)

    @Delete
    suspend fun deleteConsolidationTestReport(report: ConsolidationTestReport)

    @Query("DELETE FROM consolidation_reports WHERE id = :id")
    suspend fun deleteConsolidationReportById(id: String)

    @Query("SELECT * FROM consolidation_reports WHERE id = :reportId")
    suspend fun getConsolidationTestReport(reportId: String): ConsolidationTestReport?
}

@Dao
interface MaterialStrengthDao {
    // --- Material Strength ---
    @Query("SELECT * FROM material_strength_reports WHERE boreholeId = :boreholeId")
    fun getMaterialStrengthReportsForBorehole(boreholeId: String): Flow<List<MaterialStrengthReport>>

    @Query("SELECT * FROM material_strength_reports ORDER BY testDate DESC")
    fun getAllMaterialStrengthReports(): Flow<List<MaterialStrengthReport>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMaterialStrengthReport(report: MaterialStrengthReport)

    @Delete
    suspend fun deleteMaterialStrengthReport(report: MaterialStrengthReport)

    @Query("DELETE FROM material_strength_reports WHERE id = :id")
    suspend fun deleteMaterialStrengthReportById(id: String)

    @Query("SELECT * FROM material_strength_reports WHERE id = :reportId")
    suspend fun getMaterialStrengthReportById(reportId: String): MaterialStrengthReport?
}

@Dao
interface PermeabilityDao {
    // --- Permeability ---
    @Query("SELECT * FROM permeability_reports WHERE boreholeId = :boreholeId")
    fun getPermeabilityReportsForBorehole(boreholeId: String): Flow<List<PermeabilityReport>>

    @Query("SELECT * FROM permeability_reports ORDER BY testDate DESC")
    fun getAllPermeabilityReports(): Flow<List<PermeabilityReport>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPermeabilityReport(report: PermeabilityReport)

    @Delete
    suspend fun deletePermeabilityReport(report: PermeabilityReport)

    @Query("DELETE FROM permeability_reports WHERE id = :id")
    suspend fun deletePermeabilityReportById(id: String)

    @Query("SELECT * FROM permeability_reports WHERE id = :reportId")
    suspend fun getPermeabilityReportById(reportId: String): PermeabilityReport?
}