package com.example.soillab.strength.repo

import com.example.soillab.data.MaterialStrengthDao
import com.example.soillab.strength.MaterialStrengthTest
import com.example.soillab.strength.MaterialStrengthTestWithDetails
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

interface MaterialStrengthRepository {
    fun getTestsForBorehole(boreholeId: String): Flow<List<MaterialStrengthTestWithDetails>>
    suspend fun getTestById(id: String): MaterialStrengthTestWithDetails?
    suspend fun saveTest(test: MaterialStrengthTest)
    suspend fun deleteTest(id: String)
}

class MaterialStrengthRepositoryImpl @Inject constructor(
    private val dao: MaterialStrengthDao
) : MaterialStrengthRepository {

    override fun getTestsForBorehole(boreholeId: String): Flow<List<MaterialStrengthTestWithDetails>> =
        dao.getTestsForBorehole(boreholeId)

    override suspend fun getTestById(id: String): MaterialStrengthTestWithDetails? =
        dao.getMaterialStrengthTestWithDetails(id)

    override suspend fun saveTest(test: MaterialStrengthTest) =
        dao.insertTest(test)

    override suspend fun deleteTest(id: String) =
        dao.deleteTestById(id)
}
