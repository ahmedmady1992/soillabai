package com.example.soillab.correction.repo

import com.example.soillab.correction.OversizeCorrectionTest
import com.example.soillab.correction.OversizeCorrectionTestWithDetails
import com.example.soillab.data.OversizeCorrectionDao
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

interface OversizeCorrectionRepository {
    fun getTestsForBorehole(boreholeId: String): Flow<List<OversizeCorrectionTestWithDetails>>
    suspend fun getTestById(id: String): OversizeCorrectionTestWithDetails?
    suspend fun saveTest(test: OversizeCorrectionTest)
    suspend fun deleteTest(id: String)
}

class OversizeCorrectionRepositoryImpl @Inject constructor(
    private val dao: OversizeCorrectionDao
) : OversizeCorrectionRepository {

    override fun getTestsForBorehole(boreholeId: String): Flow<List<OversizeCorrectionTestWithDetails>> =
        dao.getTestsForBorehole(boreholeId)

    override suspend fun getTestById(id: String): OversizeCorrectionTestWithDetails? =
        dao.getOversizeCorrectionTestById(id)

    override suspend fun saveTest(test: OversizeCorrectionTest) =
        dao.saveTest(test)

    override suspend fun deleteTest(id: String) =
        dao.deleteTestById(id)
}
