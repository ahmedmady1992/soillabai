package com.example.soillab.sieveanalysis.repo

import com.example.soillab.data.ReportDao
import com.example.soillab.data.SieveDao
import com.example.soillab.data.Specification
import com.example.soillab.sieveanalysis.*
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

interface SieveRepository {
    fun getTestsForBorehole(boreholeId: String): Flow<List<SieveTestWithDetails>>
    suspend fun getTestById(id: String): SieveTestWithDetails?
    suspend fun saveTest(test: SieveTest, sieves: List<SieveEntity>, result: SieveResult)
    suspend fun deleteTest(testId: String)
    
    // Specifications can remain as they are, managed by a general ReportDao
    fun getAllCustomSpecs(): Flow<List<Specification>>
    suspend fun saveCustomSpec(spec: Specification)
    suspend fun deleteCustomSpec(spec: Specification)
}

@Singleton
class SieveRepositoryImpl @Inject constructor(
    private val sieveDao: SieveDao,
    private val reportDao: ReportDao // Inject the general ReportDao for CustomSpecs
) : SieveRepository {

    override fun getTestsForBorehole(boreholeId: String): Flow<List<SieveTestWithDetails>> {
        return sieveDao.getTestsForBorehole(boreholeId)
    }

    override suspend fun getTestById(id: String): SieveTestWithDetails? {
        return sieveDao.getSieveTestWithDetails(id)
    }

    override suspend fun saveTest(test: SieveTest, sieves: List<SieveEntity>, result: SieveResult) {
        sieveDao.saveCompleteTest(test, sieves, result)
    }

    override suspend fun deleteTest(testId: String) {
        sieveDao.deleteTestById(testId)
    }

    override fun getAllCustomSpecs(): Flow<List<Specification>> {
        return reportDao.getAllCustomSpecs()
    }

    override suspend fun saveCustomSpec(spec: Specification) {
        reportDao.insertCustomSpec(spec)
    }

    override suspend fun deleteCustomSpec(spec: Specification) {
        reportDao.deleteCustomSpec(spec)
    }
}
