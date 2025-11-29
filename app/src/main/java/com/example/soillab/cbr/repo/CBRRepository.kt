package com.example.soillab.cbr.repo

import com.example.soillab.cbr.*
import com.example.soillab.data.CbrDao
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

interface CbrRepository {
    fun getTestsForBorehole(boreholeId: String): Flow<List<CbrTestWithDetails>>
    suspend fun getTestById(id: String): CbrTestWithDetails?
    suspend fun saveTest(test: CbrTest, points: List<CbrDataPointEntity>, result: CbrResult)
    suspend fun deleteTest(testId: String)
}

class CbrRepositoryImpl @Inject constructor(
    private val cbrDao: CbrDao
) : CbrRepository {

    override fun getTestsForBorehole(boreholeId: String): Flow<List<CbrTestWithDetails>> =
        cbrDao.getTestsForBorehole(boreholeId)

    override suspend fun getTestById(id: String): CbrTestWithDetails? =
        cbrDao.getCbrTestWithDetails(id)

    override suspend fun saveTest(test: CbrTest, points: List<CbrDataPointEntity>, result: CbrResult) =
        cbrDao.saveCompleteTest(test, points, result)

    override suspend fun deleteTest(testId: String) {
        cbrDao.deleteTestById(testId)
    }
}
