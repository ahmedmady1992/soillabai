package com.example.soillab.fwd.repo

import com.example.soillab.data.FwdDao
import com.example.soillab.fwd.FwdResult
import com.example.soillab.fwd.FwdSensorReadingEntity
import com.example.soillab.fwd.FwdTest
import com.example.soillab.fwd.FwdTestWithDetails
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

interface FwdRepository {
    fun getTestsForBorehole(boreholeId: String): Flow<List<FwdTestWithDetails>>
    suspend fun getTestById(id: String): FwdTestWithDetails?
    suspend fun saveTest(test: FwdTest, readings: List<FwdSensorReadingEntity>, result: FwdResult)
    suspend fun deleteTest(id: String)
}

class FwdRepositoryImpl @Inject constructor(
    private val fwdDao: FwdDao
) : FwdRepository {

    override fun getTestsForBorehole(boreholeId: String): Flow<List<FwdTestWithDetails>> =
        fwdDao.getTestsForBorehole(boreholeId)

    override suspend fun getTestById(id: String): FwdTestWithDetails? =
        fwdDao.getFwdTestWithDetails(id)

    override suspend fun saveTest(test: FwdTest, readings: List<FwdSensorReadingEntity>, result: FwdResult) =
        fwdDao.saveCompleteTest(test, readings, result)

    override suspend fun deleteTest(id: String) {
        fwdDao.deleteTestById(id)
    }
}
