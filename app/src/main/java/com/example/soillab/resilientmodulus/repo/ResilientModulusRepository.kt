package com.example.soillab.resilientmodulus.repo

import com.example.soillab.data.ResilientModulusDao
import com.example.soillab.resilientmodulus.*
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

interface ResilientModulusRepository {
    fun getTestsForBorehole(boreholeId: String): Flow<List<ResilientModulusTestWithDetails>>
    suspend fun getTestById(id: String): ResilientModulusTestWithDetails?
    suspend fun saveTest(test: ResilientModulusTest, points: List<ModulusTestPointEntity>, result: ResilientModulusResult)
    suspend fun deleteTest(id: String)
}

class ResilientModulusRepositoryImpl @Inject constructor(
    private val dao: ResilientModulusDao
) : ResilientModulusRepository {

    override fun getTestsForBorehole(boreholeId: String): Flow<List<ResilientModulusTestWithDetails>> =
        dao.getTestsForBorehole(boreholeId)

    override suspend fun getTestById(id: String): ResilientModulusTestWithDetails? =
        dao.getResilientModulusTestWithDetails(id)

    override suspend fun saveTest(test: ResilientModulusTest, points: List<ModulusTestPointEntity>, result: ResilientModulusResult) =
        dao.saveCompleteTest(test, points, result)

    override suspend fun deleteTest(id: String) =
        dao.deleteTestById(id)
}
