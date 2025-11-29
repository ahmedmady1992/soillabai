package com.example.soillab.liquidlimittest.repo

import com.example.soillab.data.AtterbergDao
import com.example.soillab.liquidlimittest.AtterbergResult
import com.example.soillab.liquidlimittest.AtterbergTest
import com.example.soillab.liquidlimittest.AtterbergTestWithDetails
import com.example.soillab.liquidlimittest.LiquidLimitSampleEntity
import com.example.soillab.liquidlimittest.PlasticLimitSampleEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/**
 * Repository مسؤول فقط عن بيانات حدود أتربرج.
 * الموقع: داخل package الاختبار الخاص به (Feature-based packaging).
 */
interface AtterbergRepository {
    val allAtterbergTestsWithDetails: Flow<List<AtterbergTestWithDetails>>
    fun getAtterbergTestsForBorehole(boreholeId: String): Flow<List<AtterbergTestWithDetails>>
    suspend fun getAtterbergTestById(id: String): AtterbergTestWithDetails?
    suspend fun saveCompleteAtterbergTest(test: AtterbergTest, llSamples: List<LiquidLimitSampleEntity>, plSamples: List<PlasticLimitSampleEntity>, result: AtterbergResult)
    suspend fun deleteAtterbergTest(testId: String)
}

class AtterbergRepositoryImpl @Inject constructor(
    private val atterbergDao: AtterbergDao
) : AtterbergRepository {

    override val allAtterbergTestsWithDetails: Flow<List<AtterbergTestWithDetails>> =
        atterbergDao.getAllAtterbergTestsWithDetails()

    override fun getAtterbergTestsForBorehole(boreholeId: String): Flow<List<AtterbergTestWithDetails>> =
        atterbergDao.getTestsForBorehole(boreholeId)

    override suspend fun getAtterbergTestById(id: String): AtterbergTestWithDetails? =
        atterbergDao.getAtterbergTestById(id)

    override suspend fun saveCompleteAtterbergTest(test: AtterbergTest, llSamples: List<LiquidLimitSampleEntity>, plSamples: List<PlasticLimitSampleEntity>, result: AtterbergResult) =
        atterbergDao.saveCompleteTest(test, llSamples, plSamples, result)

    override suspend fun deleteAtterbergTest(testId: String) {
        atterbergDao.deleteTestById(testId)
    }
}