package com.example.soillab.hydrometer.repo

import com.example.soillab.data.HydrometerDao
import com.example.soillab.data.HydrometerReadingEntity
import com.example.soillab.data.HydrometerResult
import com.example.soillab.data.HydrometerTest
import com.example.soillab.data.HydrometerTestDetails
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HydrometerRepository @Inject constructor(private val hydrometerDao: HydrometerDao) {

    suspend fun getTestById(testId: String): HydrometerTestDetails? {
        return hydrometerDao.getHydrometerTestWithDetails(testId)
    }

    suspend fun saveTest(
        test: HydrometerTest,
        readings: List<HydrometerReadingEntity>,
        result: HydrometerResult
    ) {
        hydrometerDao.saveCompleteTest(test, readings, result)
    }
}
