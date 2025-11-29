package com.example.soillab.cbr.repo

import com.example.soillab.cbr.*
import com.example.soillab.data.CbrDao
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

interface CbrRepository {
    // Single Test
    fun getTestWithDetails(id: String): Flow<CbrTestWithDetails?>
    suspend fun saveCbrTest(test: CbrTestWithDetails)
    suspend fun deleteTest(testId: String)

    // Design Test
    suspend fun saveDesignTest(designTest: DesignCbrTest, specimens: List<CbrSpecimenWithPoints>)
    suspend fun getDesignTestById(id: String): DesignCbrTestWithDetails?
}

class CbrRepositoryImpl @Inject constructor(
    private val cbrDao: CbrDao
) : CbrRepository {

    override fun getTestWithDetails(id: String): Flow<CbrTestWithDetails?> =
        cbrDao.getCbrTestWithDetailsFlow(id)

    override suspend fun saveCbrTest(test: CbrTestWithDetails) {
        cbrDao.saveCompleteTest(test.test, test.points, test.result)
    }

    override suspend fun deleteTest(testId: String) {
        cbrDao.deleteTestById(testId)
    }

    override suspend fun saveDesignTest(
        designTest: DesignCbrTest,
        specimens: List<CbrSpecimenWithPoints>
    ) {
        cbrDao.saveCompleteDesignTest(designTest, specimens)
    }

    override suspend fun getDesignTestById(id: String): DesignCbrTestWithDetails? {
        return cbrDao.getDesignTestWithDetails(id)
    }
}
