package com.example.soillab.asphalt.common

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface AsphaltDao {

    // --- Mix Design (JMF) ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMixDesign(mix: AsphaltMixDesign)

    @Query("SELECT * FROM asphalt_mix_designs WHERE userId = :userId ORDER BY name ASC")
    fun getAllMixDesigns(userId: String): Flow<List<AsphaltMixDesign>>

    @Query("SELECT * FROM asphalt_mix_designs WHERE id = :id")
    suspend fun getMixDesignById(id: String): AsphaltMixDesign?

    @Delete
    suspend fun deleteMixDesign(mix: AsphaltMixDesign)

    // --- Marshall ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMarshallDesign(design: AsphaltMarshallDesign)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMarshallTest(test: AsphaltMarshallTest)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMarshallSpecimens(specimens: List<MarshallSpecimenEntity>)

    @Query("SELECT * FROM asphalt_marshall_designs WHERE boreholeId = :boreholeId AND userId = :userId")
    fun getMarshallDesigns(boreholeId: String, userId: String): Flow<List<AsphaltMarshallDesign>>

    @Query("SELECT * FROM asphalt_marshall_tests WHERE marshallDesignId = :designId")
    suspend fun getTestsForDesign(designId: String): List<AsphaltMarshallTest>

    @Query("SELECT * FROM asphalt_marshall_tests WHERE boreholeId = :boreholeId AND userId = :userId")
    fun getMarshallTests(boreholeId: String, userId: String): Flow<List<AsphaltMarshallTest>>

    @Query("SELECT * FROM marshall_specimens WHERE testId = :testId")
    suspend fun getMarshallSpecimens(testId: String): List<MarshallSpecimenEntity>

    // --- Superpave ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSuperpaveTest(test: AsphaltSuperpaveTest)

    @Query("SELECT * FROM asphalt_superpave_tests WHERE boreholeId = :boreholeId AND userId = :userId")
    fun getGmmTests(boreholeId: String, userId: String): Flow<List<AsphaltSuperpaveTest>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGmmSpecimens(specimens: List<AsphaltGmmSpecimen>)

    @Query("SELECT * FROM asphalt_gmm_specimens WHERE testId = :testId")
    suspend fun getGmmSpecimens(testId: String): List<AsphaltGmmSpecimen>

    // --- Extraction ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExtractionTest(test: AsphaltExtractionTest)

    // --- Core Density ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCoreDensityTest(test: AsphaltCoreDensityTest)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCoreSpecimens(specimens: List<CoreSpecimenEntity>)

    @Query("SELECT * FROM asphalt_core_density_tests WHERE boreholeId = :boreholeId AND userId = :userId")
    fun getCoreDensityTests(boreholeId: String, userId: String): Flow<List<AsphaltCoreDensityTest>>

    @Query("SELECT * FROM asphalt_core_specimens WHERE testId = :testId")
    suspend fun getCoreSpecimens(testId: String): List<CoreSpecimenEntity>

    // --- Spray Rate ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSprayRateTest(test: AsphaltSprayRateTest)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSprayTrays(trays: List<TraySpecimenEntity>)

    @Query("SELECT * FROM asphalt_spray_rate_tests WHERE boreholeId = :boreholeId AND userId = :userId")
    fun getSprayRateTests(boreholeId: String, userId: String): Flow<List<AsphaltSprayRateTest>>

    @Query("SELECT * FROM asphalt_spray_trays WHERE testId = :testId")
    suspend fun getSprayTrays(testId: String): List<TraySpecimenEntity>

    // --- Extraction Gradation ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExtractionSievingTest(test: AsphaltExtractionSievingTest)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExtractionSieveEntries(entries: List<AsphaltExtractionSieveEntry>)

    @Query("SELECT * FROM asphalt_extraction_sieving_tests WHERE boreholeId = :boreholeId AND userId = :userId")
    fun getExtractionSievingTests(boreholeId: String, userId: String): Flow<List<AsphaltExtractionSievingTest>>

    @Query("SELECT * FROM asphalt_extraction_sieve_entries WHERE testId = :testId")
    suspend fun getExtractionSieveEntries(testId: String): List<AsphaltExtractionSieveEntry>

    // --- TSR ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTsrTest(test: AsphaltTsrTest)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTsrSpecimens(specimens: List<AsphaltTsrSpecimen>)

    @Query("SELECT * FROM asphalt_tsr_tests WHERE boreholeId = :boreholeId AND userId = :userId")
    fun getTsrTests(boreholeId: String, userId: String): Flow<List<AsphaltTsrTest>>

    @Query("SELECT * FROM asphalt_tsr_specimens WHERE testId = :testId")
    suspend fun getTsrSpecimens(testId: String): List<AsphaltTsrSpecimen>
    
    // --- Additional Links ---
    @Query("SELECT * FROM asphalt_extraction_tests WHERE userId = :userId")
    fun getAllExtractions(userId: String): Flow<List<AsphaltExtractionTest>>
}
