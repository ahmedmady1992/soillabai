package com.soilmaster.lab.asphalt.common

import androidx.room.*
import com.soilmaster.lab.asphalt.batching.AsphaltBatchFractionTest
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

    @Query("SELECT * FROM asphalt_marshall_designs WHERE designId = :id AND userId = :userId")
    suspend fun getMarshallDesignById(id: String, userId: String): AsphaltMarshallDesign?

    @Query("SELECT * FROM asphalt_marshall_tests WHERE testId = :id AND userId = :userId")
    suspend fun getMarshallTestById(id: String, userId: String): AsphaltMarshallTest?

    @Transaction
    suspend fun getMarshallTestWithDetails(testId: String, userId: String): MarshallTestWithDetails? {
        val test = getMarshallTestById(testId, userId) ?: return null
        return MarshallTestWithDetails(test, getMarshallSpecimens(testId))
    }

    @Query("SELECT * FROM asphalt_marshall_tests WHERE marshallDesignId = :designId")
    suspend fun getTestsForDesign(designId: String): List<AsphaltMarshallTest>

    @Query("SELECT * FROM asphalt_marshall_tests WHERE boreholeId = :boreholeId AND userId = :userId")
    fun getMarshallTests(boreholeId: String, userId: String): Flow<List<AsphaltMarshallTest>>

    @Query("SELECT * FROM marshall_specimens WHERE testId = :testId")
    suspend fun getMarshallSpecimens(testId: String): List<MarshallSpecimenEntity>

    @Transaction
    suspend fun saveMarshallTest(test: AsphaltMarshallTest, specimens: List<MarshallSpecimenEntity>) {
        insertMarshallTest(test)
        insertMarshallSpecimens(specimens)
    }

    @Transaction
    suspend fun saveMarshallDesign(design: AsphaltMarshallDesign) {
        insertMarshallDesign(design)
    }

    // --- Superpave ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSuperpaveTest(test: AsphaltSuperpaveTest)

    @Query("SELECT * FROM asphalt_superpave_tests WHERE testId = :id AND userId = :userId")
    suspend fun getSuperpaveTestById(id: String, userId: String): AsphaltSuperpaveTest?

    @Transaction
    suspend fun getSuperpaveTestWithDetails(testId: String, userId: String): SuperpaveTestWithDetails? {
        val test = getSuperpaveTestById(testId, userId) ?: return null
        return SuperpaveTestWithDetails(test, getGmmSpecimens(testId))
    }

    @Query("SELECT * FROM asphalt_superpave_tests WHERE boreholeId = :boreholeId AND userId = :userId")
    fun getGmmTests(boreholeId: String, userId: String): Flow<List<AsphaltSuperpaveTest>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGmmSpecimens(specimens: List<AsphaltGmmSpecimen>)

    @Query("SELECT * FROM asphalt_gmm_specimens WHERE testId = :testId")
    suspend fun getGmmSpecimens(testId: String): List<AsphaltGmmSpecimen>

    @Transaction
    suspend fun saveSuperpaveTest(test: AsphaltSuperpaveTest, specimens: List<AsphaltGmmSpecimen>) {
        insertSuperpaveTest(test)
        insertGmmSpecimens(specimens)
    }

    // --- Extraction ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExtractionTest(test: AsphaltExtractionTest)

    @Query("SELECT * FROM asphalt_extraction_tests WHERE testId = :id AND userId = :userId")
    suspend fun getExtractionTestById(id: String, userId: String): AsphaltExtractionTest?

    @Transaction
    suspend fun saveExtractionTest(test: AsphaltExtractionTest) {
        insertExtractionTest(test)
    }

    // --- Core Density ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCoreDensityTest(test: AsphaltCoreDensityTest)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCoreSpecimens(specimens: List<CoreSpecimenEntity>)

    @Query("SELECT * FROM asphalt_core_density_tests WHERE testId = :id AND userId = :userId")
    suspend fun getCoreDensityTestById(id: String, userId: String): AsphaltCoreDensityTest?

    @Transaction
    suspend fun getCoreDensityTestWithDetails(testId: String, userId: String): CoreDensityTestWithDetails? {
        val test = getCoreDensityTestById(testId, userId) ?: return null
        return CoreDensityTestWithDetails(test, getCoreSpecimens(testId))
    }

    @Query("SELECT * FROM asphalt_core_density_tests WHERE boreholeId = :boreholeId AND userId = :userId")
    fun getCoreDensityTests(boreholeId: String, userId: String): Flow<List<AsphaltCoreDensityTest>>

    @Query("SELECT * FROM asphalt_core_specimens WHERE testId = :testId")
    suspend fun getCoreSpecimens(testId: String): List<CoreSpecimenEntity>

    @Transaction
    suspend fun saveCoreDensityTest(test: AsphaltCoreDensityTest, specimens: List<CoreSpecimenEntity>) {
        insertCoreDensityTest(test)
        insertCoreSpecimens(specimens)
    }

    // --- Spray Rate ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSprayRateTest(test: AsphaltSprayRateTest)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSprayTrays(trays: List<TraySpecimenEntity>)

    @Query("SELECT * FROM asphalt_spray_rate_tests WHERE testId = :id AND userId = :userId")
    suspend fun getSprayRateTestById(id: String, userId: String): AsphaltSprayRateTest?

    @Transaction
    suspend fun getSprayRateTestWithDetails(testId: String, userId: String): SprayRateTestWithDetails? {
        val test = getSprayRateTestById(testId, userId) ?: return null
        return SprayRateTestWithDetails(test, getSprayTrays(testId))
    }

    @Query("SELECT * FROM asphalt_spray_rate_tests WHERE boreholeId = :boreholeId AND userId = :userId")
    fun getSprayRateTests(boreholeId: String, userId: String): Flow<List<AsphaltSprayRateTest>>

    @Query("SELECT * FROM asphalt_spray_trays WHERE testId = :testId")
    suspend fun getSprayTrays(testId: String): List<TraySpecimenEntity>

    @Transaction
    suspend fun saveSprayRateTest(test: AsphaltSprayRateTest, trays: List<TraySpecimenEntity>) {
        insertSprayRateTest(test)
        insertSprayTrays(trays)
    }

    // --- Extraction Gradation ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExtractionSievingTest(test: AsphaltExtractionSievingTest)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExtractionSieveEntries(entries: List<AsphaltExtractionSieveEntry>)

    @Query("SELECT * FROM asphalt_extraction_sieving_tests WHERE testId = :id AND userId = :userId")
    suspend fun getExtractionSievingTestById(id: String, userId: String): AsphaltExtractionSievingTest?

    @Transaction
    suspend fun getExtractionSievingTestWithDetails(testId: String, userId: String): ExtractedSieveTestWithDetails? {
        val test = getExtractionSievingTestById(testId, userId) ?: return null
        return ExtractedSieveTestWithDetails(test, getExtractionSieveEntries(testId))
    }

    @Query("SELECT * FROM asphalt_extraction_sieving_tests WHERE boreholeId = :boreholeId AND userId = :userId")
    fun getExtractionSievingTests(boreholeId: String, userId: String): Flow<List<AsphaltExtractionSievingTest>>

    @Query("SELECT * FROM asphalt_extraction_sieve_entries WHERE testId = :testId")
    suspend fun getExtractionSieveEntries(testId: String): List<AsphaltExtractionSieveEntry>

    @Transaction
    suspend fun saveExtractionSievingTest(test: AsphaltExtractionSievingTest, sieves: List<AsphaltExtractionSieveEntry>) {
        insertExtractionSievingTest(test)
        insertExtractionSieveEntries(sieves)
    }

    // --- TSR ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTsrTest(test: AsphaltTsrTest)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTsrSpecimens(specimens: List<AsphaltTsrSpecimen>)

    @Query("SELECT * FROM asphalt_tsr_tests WHERE testId = :id AND userId = :userId")
    suspend fun getTsrTestById(id: String, userId: String): AsphaltTsrTest?

    @Transaction
    suspend fun getTsrTestWithDetails(testId: String, userId: String): TsrTestWithDetails? {
        val test = getTsrTestById(testId, userId) ?: return null
        return TsrTestWithDetails(test, getTsrSpecimens(testId))
    }

    @Query("SELECT * FROM asphalt_tsr_tests WHERE boreholeId = :boreholeId AND userId = :userId")
    fun getTsrTests(boreholeId: String, userId: String): Flow<List<AsphaltTsrTest>>

    @Query("SELECT * FROM asphalt_tsr_specimens WHERE testId = :testId")
    suspend fun getTsrSpecimens(testId: String): List<AsphaltTsrSpecimen>

    @Transaction
    suspend fun saveTsrTest(test: AsphaltTsrTest, specimens: List<AsphaltTsrSpecimen>) {
        insertTsrTest(test)
        insertTsrSpecimens(specimens)
    }
    
    // --- Delete Methods ---
    @Query("DELETE FROM asphalt_marshall_tests WHERE testId = :id AND userId = :userId")
    suspend fun deleteMarshallTestById(id: String, userId: String)

    @Query("DELETE FROM asphalt_marshall_designs WHERE designId = :id AND userId = :userId")
    suspend fun deleteMarshallDesignById(id: String, userId: String)

    @Query("DELETE FROM asphalt_extraction_tests WHERE testId = :id AND userId = :userId")
    suspend fun deleteExtractionTestById(id: String, userId: String)

    @Query("DELETE FROM asphalt_superpave_tests WHERE testId = :id AND userId = :userId")
    suspend fun deleteSuperpaveTestById(id: String, userId: String)

    @Query("DELETE FROM asphalt_core_density_tests WHERE testId = :id AND userId = :userId")
    suspend fun deleteCoreDensityTestById(id: String, userId: String)

    @Query("DELETE FROM asphalt_spray_rate_tests WHERE testId = :id AND userId = :userId")
    suspend fun deleteSprayRateTestById(id: String, userId: String)

    @Query("DELETE FROM asphalt_extraction_sieving_tests WHERE testId = :id AND userId = :userId")
    suspend fun deleteExtractionSievingTestById(id: String, userId: String)

    @Query("DELETE FROM asphalt_tsr_tests WHERE testId = :id AND userId = :userId")
    suspend fun deleteTsrTestById(id: String, userId: String)

    // --- Additional Links ---
    @Query("SELECT * FROM asphalt_extraction_tests WHERE userId = :userId")
    fun getAllExtractions(userId: String): Flow<List<AsphaltExtractionTest>>

    // --- Combined Aggregate Specific Gravity (Blend) ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAggregateBlendTest(test: AsphaltAggregateBlendTest)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAggregateBlendBins(bins: List<AggregateBlendBin>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAggregateBlendTrials(trials: List<AggregateBlendTrial>)

    @Query("SELECT * FROM asphalt_aggregate_blend_tests WHERE testId = :id AND userId = :userId")
    suspend fun getAggregateBlendTestById(id: String, userId: String): AsphaltAggregateBlendTest?

    @Query("SELECT * FROM asphalt_blend_bins WHERE testId = :testId")
    suspend fun getAggregateBlendBins(testId: String): List<AggregateBlendBin>

    @Query("SELECT * FROM asphalt_blend_trials WHERE testId = :testId")
    suspend fun getAggregateBlendTrials(testId: String): List<AggregateBlendTrial>

    @Transaction
    suspend fun getAggregateBlendWithDetails(testId: String, userId: String): AggregateBlendWithDetails? {
        val test = getAggregateBlendTestById(testId, userId) ?: return null
        return AggregateBlendWithDetails(test, getAggregateBlendBins(testId), getAggregateBlendTrials(testId))
    }

    @Query("SELECT * FROM asphalt_aggregate_blend_tests WHERE boreholeId = :boreholeId AND userId = :userId")
    fun getAggregateBlendTests(boreholeId: String, userId: String): Flow<List<AsphaltAggregateBlendTest>>

    @Transaction
    suspend fun saveAggregateBlendTest(test: AsphaltAggregateBlendTest, bins: List<AggregateBlendBin>, trials: List<AggregateBlendTrial>) {
        insertAggregateBlendTest(test)
        insertAggregateBlendBins(bins)
        insertAggregateBlendTrials(trials)
    }

    @Query("DELETE FROM asphalt_aggregate_blend_tests WHERE testId = :id AND userId = :userId")
    suspend fun deleteAggregateBlendTestById(id: String, userId: String)

    // --- Asphalt Batch Fraction Test ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBatchFractionTest(test: AsphaltBatchFractionTest)

    @Query("SELECT * FROM asphalt_batch_fraction_tests WHERE testId = :id AND userId = :userId")
    suspend fun getBatchFractionTestById(id: String, userId: String): AsphaltBatchFractionTest?

    @Query("SELECT * FROM asphalt_batch_fraction_tests WHERE boreholeId = :boreholeId AND userId = :userId")
    fun getBatchFractionTests(boreholeId: String, userId: String): Flow<List<AsphaltBatchFractionTest>>

    @Query("DELETE FROM asphalt_batch_fraction_tests WHERE testId = :id AND userId = :userId")
    suspend fun deleteBatchFractionTestById(id: String, userId: String)
}
