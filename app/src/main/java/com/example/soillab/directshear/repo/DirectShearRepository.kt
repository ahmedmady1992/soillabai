package com.example.soillab.directshear.repo

import com.example.soillab.data.DirectShearDao
import com.example.soillab.directshear.*
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

interface DirectShearRepository {
    fun getTestsForBorehole(boreholeId: String): Flow<List<DirectShearTestWithDetails>>
    suspend fun getTestById(id: String): DirectShearTestWithDetails?
    suspend fun saveTest(test: DirectShearTest, specimens: List<DirectShearSpecimenEntity>, result: DirectShearResult)
    suspend fun deleteTest(id: String)
}

class DirectShearRepositoryImpl @Inject constructor(
    private val directShearDao: DirectShearDao
) : DirectShearRepository {

    override fun getTestsForBorehole(boreholeId: String): Flow<List<DirectShearTestWithDetails>> =
        directShearDao.getTestsForBorehole(boreholeId)

    override suspend fun getTestById(id: String): DirectShearTestWithDetails? =
        directShearDao.getDirectShearTestWithDetails(id)

    override suspend fun saveTest(test: DirectShearTest, specimens: List<DirectShearSpecimenEntity>, result: DirectShearResult) =
        directShearDao.saveCompleteTest(test, specimens, result)

    override suspend fun deleteTest(id: String) {
        directShearDao.deleteTestById(id)
    }
}
