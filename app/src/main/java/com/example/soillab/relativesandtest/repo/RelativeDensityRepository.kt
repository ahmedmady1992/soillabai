package com.example.soillab.relativesandtest.repo

import com.example.soillab.data.RelativeDensityDao
import com.example.soillab.relativesandtest.RelativeDensityTest
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

interface RelativeDensityRepository {
    fun getTestsForBorehole(boreholeId: String): Flow<List<RelativeDensityTest>>
    suspend fun getTestById(id: String): RelativeDensityTest?
    suspend fun saveTest(test: RelativeDensityTest)
    suspend fun deleteTest(id: String)
}

class RelativeDensityRepositoryImpl @Inject constructor(
    private val dao: RelativeDensityDao
) : RelativeDensityRepository {
    override fun getTestsForBorehole(boreholeId: String): Flow<List<RelativeDensityTest>> =
        dao.getTestsForBorehole(boreholeId)

    override suspend fun getTestById(id: String): RelativeDensityTest? =
        dao.getRelativeDensityTest(id)

    override suspend fun saveTest(test: RelativeDensityTest) =
        dao.saveTest(test)

    override suspend fun deleteTest(id: String) =
        dao.deleteTestById(id)
}
