package com.example.soillab.proctor.repo

import com.example.soillab.data.ProctorDao
import com.example.soillab.proctor.ProctorTestWithDetails
import com.example.soillab.proctor.ProctorTest
import com.example.soillab.proctor.ProctorDataPointEntity
import com.example.soillab.proctor.ProctorResult
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

interface ProctorRepository {
    fun getTestsForBorehole(boreholeId: String): Flow<List<ProctorTestWithDetails>>
    suspend fun getTestById(id: String): ProctorTestWithDetails?
    suspend fun saveTest(test: ProctorTest, points: List<ProctorDataPointEntity>, result: ProctorResult)
    suspend fun deleteTest(testId: String)
}

class ProctorRepositoryImpl @Inject constructor(
    private val proctorDao: ProctorDao
) : ProctorRepository {

    override fun getTestsForBorehole(boreholeId: String): Flow<List<ProctorTestWithDetails>> =
        proctorDao.getTestsForBorehole(boreholeId)

    override suspend fun getTestById(id: String): ProctorTestWithDetails? =
        proctorDao.getProctorTestWithDetails(id)

    override suspend fun saveTest(test: ProctorTest, points: List<ProctorDataPointEntity>, result: ProctorResult) =
        proctorDao.saveCompleteTest(test, points, result)

    override suspend fun deleteTest(testId: String) {
        proctorDao.deleteTestById(testId)
    }
}