package com.example.soillab.specificgravity.repo

import com.example.soillab.data.SpecificGravityDao
import com.example.soillab.specificgravity.SpecificGravityTest
import com.example.soillab.specificgravity.SpecificGravityTestWithDetails
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

interface SpecificGravityRepository {
    fun getTestsForBorehole(boreholeId: String): Flow<List<SpecificGravityTestWithDetails>>
    suspend fun getTestById(id: String): SpecificGravityTestWithDetails?
    suspend fun saveTest(test: SpecificGravityTest)
    suspend fun deleteTest(id: String)
}

class SpecificGravityRepositoryImpl @Inject constructor(
    private val specificGravityDao: SpecificGravityDao
) : SpecificGravityRepository {

    override fun getTestsForBorehole(boreholeId: String): Flow<List<SpecificGravityTestWithDetails>> =
        specificGravityDao.getTestsForBorehole(boreholeId)

    override suspend fun getTestById(id: String): SpecificGravityTestWithDetails? =
        specificGravityDao.getSpecificGravityTest(id)

    override suspend fun saveTest(test: SpecificGravityTest) =
        specificGravityDao.saveTest(test)

    override suspend fun deleteTest(id: String) {
        specificGravityDao.deleteTestById(id)
    }
}
