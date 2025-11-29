package com.example.soillab.dcp.repo

import com.example.soillab.data.DcpDao
import com.example.soillab.dcp.*
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

interface DcpRepository {
    fun getTestsForBorehole(boreholeId: String): Flow<List<DcpTestWithDetails>>
    suspend fun getTestById(id: String): DcpTestWithDetails?
    suspend fun saveTest(test: DcpTest, readings: List<DcpReadingEntity>, result: DcpResult)
    suspend fun deleteTest(id: String)
}

class DcpRepositoryImpl @Inject constructor(
    private val dcpDao: DcpDao
) : DcpRepository {

    override fun getTestsForBorehole(boreholeId: String): Flow<List<DcpTestWithDetails>> =
        dcpDao.getTestsForBorehole(boreholeId)

    override suspend fun getTestById(id: String): DcpTestWithDetails? =
        dcpDao.getDcpTestWithDetails(id)

    override suspend fun saveTest(test: DcpTest, readings: List<DcpReadingEntity>, result: DcpResult) =
        dcpDao.saveCompleteTest(test, readings, result)

    override suspend fun deleteTest(id: String) {
        dcpDao.deleteTestById(id)
    }
}
