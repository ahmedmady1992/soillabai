package com.example.soillab.permeability.repo

import com.example.soillab.data.PermeabilityDao
import com.example.soillab.permeability.PermeabilityTest
import com.example.soillab.permeability.PermeabilityTestWithDetails
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

interface PermeabilityRepository {
    fun getTestsForBorehole(boreholeId: String): Flow<List<PermeabilityTestWithDetails>>
    suspend fun getTestById(id: String): PermeabilityTestWithDetails?
    suspend fun saveTest(test: PermeabilityTest)
    suspend fun deleteTest(id: String)
}

class PermeabilityRepositoryImpl @Inject constructor(
    private val permeabilityDao: PermeabilityDao
) : PermeabilityRepository {

    override fun getTestsForBorehole(boreholeId: String): Flow<List<PermeabilityTestWithDetails>> =
        permeabilityDao.getTestsForBorehole(boreholeId)

    override suspend fun getTestById(id: String): PermeabilityTestWithDetails? =
        permeabilityDao.getPermeabilityTestById(id)

    override suspend fun saveTest(test: PermeabilityTest) =
        permeabilityDao.insertTest(test)

    override suspend fun deleteTest(id: String) {
        permeabilityDao.deleteTestById(id)
    }
}
