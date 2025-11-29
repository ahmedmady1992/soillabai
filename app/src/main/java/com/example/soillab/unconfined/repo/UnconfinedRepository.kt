package com.example.soillab.unconfined.repo

import com.example.soillab.data.UnconfinedDao
import com.example.soillab.unconfined.UnconfinedTest
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

interface UnconfinedRepository {
    fun getTestsForBorehole(boreholeId: String): Flow<List<UnconfinedTest>>
    suspend fun getTestById(id: String): UnconfinedTest?
    suspend fun saveTest(test: UnconfinedTest)
    suspend fun deleteTest(id: String)
}

class UnconfinedRepositoryImpl @Inject constructor(
    private val unconfinedDao: UnconfinedDao
) : UnconfinedRepository {

    override fun getTestsForBorehole(boreholeId: String): Flow<List<UnconfinedTest>> =
        unconfinedDao.getTestsForBorehole(boreholeId)

    override suspend fun getTestById(id: String): UnconfinedTest? =
        unconfinedDao.getUnconfinedTest(id)

    override suspend fun saveTest(test: UnconfinedTest) =
        unconfinedDao.saveTest(test)

    override suspend fun deleteTest(id: String) {
        unconfinedDao.deleteTestById(id)
    }
}
