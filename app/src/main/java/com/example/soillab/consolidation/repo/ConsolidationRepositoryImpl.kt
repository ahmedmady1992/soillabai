package com.example.soillab.consolidation.repo

import com.example.soillab.consolidation.ConsolidationDao
import com.example.soillab.consolidation.ConsolidationEntity
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ConsolidationRepositoryImpl @Inject constructor(
    private val consolidationDao: ConsolidationDao
) : ConsolidationRepository {
    override suspend fun saveConsolidationTest(consolidationEntity: ConsolidationEntity) {
        consolidationDao.insertConsolidationTest(consolidationEntity)
    }
}