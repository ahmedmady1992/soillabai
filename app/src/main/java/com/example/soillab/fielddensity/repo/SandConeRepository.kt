package com.example.soillab.fielddensity.repo

import com.example.soillab.data.SandConeDao
import com.example.soillab.fielddensity.SandConeTest
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

interface SandConeRepository {
    fun getTestsForBorehole(boreholeId: String): Flow<List<SandConeTest>>
    suspend fun getTestById(id: String): SandConeTest?
    suspend fun saveTest(test: SandConeTest)
    suspend fun deleteTest(testId: String)
}

class SandConeRepositoryImpl @Inject constructor(
    private val sandConeDao: SandConeDao
) : SandConeRepository {

    override fun getTestsForBorehole(boreholeId: String): Flow<List<SandConeTest>> =
        sandConeDao.getTestsForBorehole(boreholeId)

    override suspend fun getTestById(id: String): SandConeTest? =
        sandConeDao.getSandConeTest(id)

    override suspend fun saveTest(test: SandConeTest) =
        sandConeDao.saveTest(test)

    override suspend fun deleteTest(testId: String) {
        sandConeDao.deleteTestById(testId)
    }
}
