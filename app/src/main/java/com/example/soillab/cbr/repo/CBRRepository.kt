package com.example.soillab.cbr.repo

import com.example.soillab.cbr.*
import com.example.soillab.data.CbrDao
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

interface CbrRepository {
    // Single Test
    suspend fun getTestById(id: String): CbrTestWithDetails?
    suspend fun saveTest(test: CbrTest, points: List<CbrDataPointEntity>, result: CbrResult)
    suspend fun deleteTest(testId: String)

    // Design Test
    suspend fun saveDesignTest(designTest: DesignCbrTest, specimens: List<CbrSpecimenWithPoints>)
    suspend fun getDesignTestById(id: String): DesignCbrTestWithDetails?
}

class CbrRepositoryImpl @Inject constructor(
    private val cbrDao: CbrDao
) : CbrRepository {

    override suspend fun getTestById(id: String): CbrTestWithDetails? =
        cbrDao.getCbrTestById(id)

    override suspend fun saveTest(test: CbrTest, points: List<CbrDataPointEntity>, result: CbrResult) =
        cbrDao.saveCompleteTest(test, points, result)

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
