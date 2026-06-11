package com.example.soillab.asphalt.repo

import com.example.soillab.asphalt.common.*
import com.example.soillab.sync.SupabaseSyncManager
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

interface AsphaltRepository {
    fun getAllMixDesigns(userId: String): Flow<List<AsphaltMixDesign>>
    suspend fun getMixDesignById(id: String): AsphaltMixDesign?
    suspend fun saveMixDesign(design: AsphaltMixDesign)
    suspend fun deleteMixDesign(design: AsphaltMixDesign)

    fun getMarshallTests(boreholeId: String, userId: String): Flow<List<AsphaltMarshallTest>>
    suspend fun saveMarshallTest(test: AsphaltMarshallTest, specimens: List<MarshallSpecimenEntity>)
    suspend fun getSpecimensForTest(testId: String): List<MarshallSpecimenEntity>

    fun getMarshallDesigns(boreholeId: String, userId: String): Flow<List<AsphaltMarshallDesign>>
    suspend fun saveMarshallDesign(design: AsphaltMarshallDesign)
    suspend fun getTestsForDesign(designId: String): List<AsphaltMarshallTest>

    fun getCoreDensityTests(boreholeId: String, userId: String): Flow<List<AsphaltCoreDensityTest>>
    suspend fun saveCoreDensityTest(test: AsphaltCoreDensityTest, specimens: List<CoreSpecimenEntity>)
    suspend fun getCoreSpecimens(testId: String): List<CoreSpecimenEntity>

    suspend fun saveSuperpaveTest(test: AsphaltSuperpaveTest, specimens: List<AsphaltGmmSpecimen>)
    fun getGmmTests(boreholeId: String, userId: String): Flow<List<AsphaltSuperpaveTest>>
    suspend fun getGmmSpecimens(testId: String): List<AsphaltGmmSpecimen>
    suspend fun saveExtractionTest(test: AsphaltExtractionTest)

    fun getSprayRateTests(boreholeId: String, userId: String): Flow<List<AsphaltSprayRateTest>>
    suspend fun saveSprayRateTest(test: AsphaltSprayRateTest, trays: List<TraySpecimenEntity>)
    suspend fun getSprayTrays(testId: String): List<TraySpecimenEntity>

    fun getAllExtractions(userId: String): Flow<List<AsphaltExtractionTest>>
    fun getExtractionSievingTests(boreholeId: String, userId: String): Flow<List<AsphaltExtractionSievingTest>>
    suspend fun saveExtractionSievingTest(test: AsphaltExtractionSievingTest, entries: List<AsphaltExtractionSieveEntry>)
    suspend fun getExtractionSieveEntries(testId: String): List<AsphaltExtractionSieveEntry>

    fun getTsrTests(boreholeId: String, userId: String): Flow<List<AsphaltTsrTest>>
    suspend fun saveTsrTest(test: AsphaltTsrTest, specimens: List<AsphaltTsrSpecimen>)
    suspend fun getTsrSpecimens(testId: String): List<AsphaltTsrSpecimen>

    // --- Combined Aggregate Blend SG ---
    fun getAggregateBlendTests(boreholeId: String, userId: String): Flow<List<AsphaltAggregateBlendTest>>
    suspend fun getAggregateBlendWithDetails(testId: String, userId: String): AggregateBlendWithDetails?
    suspend fun saveAggregateBlendTest(test: AsphaltAggregateBlendTest, bins: List<AggregateBlendBin>, trials: List<AggregateBlendTrial>)
}

@Singleton
class AsphaltRepositoryImpl @Inject constructor(
    private val asphaltDao: AsphaltDao,
    private val syncManager: SupabaseSyncManager
) : AsphaltRepository {

    override fun getAllMixDesigns(userId: String): Flow<List<AsphaltMixDesign>> = asphaltDao.getAllMixDesigns(userId)

    override suspend fun getMixDesignById(id: String): AsphaltMixDesign? = asphaltDao.getMixDesignById(id)

    override suspend fun saveMixDesign(design: AsphaltMixDesign) {
        asphaltDao.insertMixDesign(design)
        syncManager.syncDocument("mix_designs", design)
    }

    override suspend fun deleteMixDesign(design: AsphaltMixDesign) {
        asphaltDao.deleteMixDesign(design)
    }

    override fun getMarshallTests(boreholeId: String, userId: String): Flow<List<AsphaltMarshallTest>> =
        asphaltDao.getMarshallTests(boreholeId, userId)

    override suspend fun saveMarshallTest(test: AsphaltMarshallTest, specimens: List<MarshallSpecimenEntity>) {
        asphaltDao.insertMarshallTest(test)
        asphaltDao.insertMarshallSpecimens(specimens)
        syncManager.syncDocument("test_reports", test)
    }

    override suspend fun getSpecimensForTest(testId: String): List<MarshallSpecimenEntity> {
        return asphaltDao.getMarshallSpecimens(testId)
    }

    override fun getMarshallDesigns(boreholeId: String, userId: String): Flow<List<AsphaltMarshallDesign>> =
        asphaltDao.getMarshallDesigns(boreholeId, userId)

    override suspend fun saveMarshallDesign(design: AsphaltMarshallDesign) {
        asphaltDao.insertMarshallDesign(design)
        syncManager.syncDocument("test_reports", design)
    }

    override suspend fun getTestsForDesign(designId: String): List<AsphaltMarshallTest> =
        asphaltDao.getTestsForDesign(designId)

    override fun getCoreDensityTests(boreholeId: String, userId: String): Flow<List<AsphaltCoreDensityTest>> =
        asphaltDao.getCoreDensityTests(boreholeId, userId)

    override suspend fun saveCoreDensityTest(test: AsphaltCoreDensityTest, specimens: List<CoreSpecimenEntity>) {
        asphaltDao.insertCoreDensityTest(test)
        asphaltDao.insertCoreSpecimens(specimens)
        syncManager.syncDocument("test_reports", test)
    }

    override suspend fun getCoreSpecimens(testId: String): List<CoreSpecimenEntity> = asphaltDao.getCoreSpecimens(testId)

    override suspend fun saveSuperpaveTest(test: AsphaltSuperpaveTest, specimens: List<AsphaltGmmSpecimen>) {
        asphaltDao.insertSuperpaveTest(test)
        asphaltDao.insertGmmSpecimens(specimens)
        syncManager.syncDocument("test_reports", test)
    }

    override suspend fun getGmmSpecimens(testId: String): List<AsphaltGmmSpecimen> = asphaltDao.getGmmSpecimens(testId)

    override fun getGmmTests(boreholeId: String, userId: String): Flow<List<AsphaltSuperpaveTest>> =
        asphaltDao.getGmmTests(boreholeId, userId)

    override suspend fun saveExtractionTest(test: AsphaltExtractionTest) {
        asphaltDao.insertExtractionTest(test)
        syncManager.syncDocument("test_reports", test)
    }

    override fun getSprayRateTests(boreholeId: String, userId: String): Flow<List<AsphaltSprayRateTest>> =
        asphaltDao.getSprayRateTests(boreholeId, userId)

    override suspend fun saveSprayRateTest(test: AsphaltSprayRateTest, trays: List<TraySpecimenEntity>) {
        asphaltDao.insertSprayRateTest(test)
        asphaltDao.insertSprayTrays(trays)
        syncManager.syncDocument("test_reports", test)
    }

    override suspend fun getSprayTrays(testId: String): List<TraySpecimenEntity> = asphaltDao.getSprayTrays(testId)

    override fun getAllExtractions(userId: String): Flow<List<AsphaltExtractionTest>> = asphaltDao.getAllExtractions(userId)

    override fun getExtractionSievingTests(boreholeId: String, userId: String): Flow<List<AsphaltExtractionSievingTest>> =
        asphaltDao.getExtractionSievingTests(boreholeId, userId)

    override suspend fun saveExtractionSievingTest(test: AsphaltExtractionSievingTest, entries: List<AsphaltExtractionSieveEntry>) {
        asphaltDao.insertExtractionSievingTest(test)
        asphaltDao.insertExtractionSieveEntries(entries)
        syncManager.syncDocument("test_reports", test)
    }

    override suspend fun getExtractionSieveEntries(testId: String): List<AsphaltExtractionSieveEntry> =
        asphaltDao.getExtractionSieveEntries(testId)

    override fun getTsrTests(boreholeId: String, userId: String): Flow<List<AsphaltTsrTest>> =
        asphaltDao.getTsrTests(boreholeId, userId)

    override suspend fun saveTsrTest(test: AsphaltTsrTest, specimens: List<AsphaltTsrSpecimen>) {
        asphaltDao.insertTsrTest(test)
        asphaltDao.insertTsrSpecimens(specimens)
        syncManager.syncDocument("test_reports", test)
    }

    override suspend fun getTsrSpecimens(testId: String): List<AsphaltTsrSpecimen> =
        asphaltDao.getTsrSpecimens(testId)

    override fun getAggregateBlendTests(boreholeId: String, userId: String): Flow<List<AsphaltAggregateBlendTest>> =
        asphaltDao.getAggregateBlendTests(boreholeId, userId)

    override suspend fun getAggregateBlendWithDetails(testId: String, userId: String): AggregateBlendWithDetails? =
        asphaltDao.getAggregateBlendWithDetails(testId, userId)

    override suspend fun saveAggregateBlendTest(test: AsphaltAggregateBlendTest, bins: List<AggregateBlendBin>, trials: List<AggregateBlendTrial>) {
        asphaltDao.saveAggregateBlendTest(test, bins, trials)
        syncManager.syncDocument("test_reports", test)
    }
}
