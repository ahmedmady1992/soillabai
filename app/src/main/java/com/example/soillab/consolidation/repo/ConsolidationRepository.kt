package com.example.soillab.consolidation.repo

import com.example.soillab.consolidation.ConsolidationEntity
import java.util.UUID

interface ConsolidationRepository {
    suspend fun saveConsolidationTest(consolidationEntity: ConsolidationEntity)
    // Define other methods for your repository, e.g., get, update, delete
}