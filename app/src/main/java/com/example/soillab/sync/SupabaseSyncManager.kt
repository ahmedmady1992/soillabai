package com.example.soillab.sync

import android.util.Log
import com.example.soillab.data.*
import com.example.soillab.project.Borehole
import com.example.soillab.project.Project
import com.example.soillab.project.ProjectDao
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.serialization.json.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SupabaseSyncManager @Inject constructor(
    val supabase: SupabaseClient,
    private val projectDao: ProjectDao,
    private val reportSummaryDao: ReportSummaryDao
) {
    val syncJson = Json { 
        ignoreUnknownKeys = true 
        encodeDefaults = true
        isLenient = true
    }

    suspend inline fun <reified T : Any> syncDocument(
        tableName: String,
        data: T
    ): Result<Unit> {
        return try {
            if (tableName == "test_reports") {
                val element = syncJson.encodeToJsonElement(data).jsonObject
                
                // Extract metadata from the nested 'test'/'designTest' object or top-level
                val testObj = element["test"]?.jsonObject 
                    ?: element["designTest"]?.jsonObject 
                    ?: element
                
                val testId = testObj["testId"]?.jsonPrimitive?.content 
                    ?: testObj["designTestId"]?.jsonPrimitive?.content
                    ?: element["testId"]?.jsonPrimitive?.content 
                    ?: ""
                val userId = testObj["userId"]?.jsonPrimitive?.content 
                    ?: element["userId"]?.jsonPrimitive?.content 
                    ?: ""
                
                // Ensure bhId is valid UUID or null
                val rawBhId = testObj["boreholeId"]?.jsonPrimitive?.content 
                    ?: element["boreholeId"]?.jsonPrimitive?.content
                val bhId = if (rawBhId.isNullOrBlank()) null else rawBhId
                
                val type = testObj["testType"]?.jsonPrimitive?.content 
                    ?: element["testType"]?.jsonPrimitive?.content

                val payload = buildJsonObject {
                    put("testId", testId)
                    put("userId", userId)
                    if (bhId != null) put("boreholeId", bhId) else put("boreholeId", JsonNull)
                    put("testType", type)
                    put("data", element)
                    put("updatedAt", System.currentTimeMillis())
                }
                supabase.postgrest[tableName].upsert(payload)
            } else {
                supabase.postgrest[tableName].upsert(data)
            }
            Result.success(Unit)
        } catch (e: Exception) {
            val errorMsg = e.message ?: "Unknown Error"
            Log.e("SupabaseSync", "Failed to sync to $tableName: $errorMsg", e)
            Result.failure(Exception("Sync error ($tableName): $errorMsg"))
        }
    }

    /**
     * Specialized sync for test reports that already handles serialization.
     */
    suspend fun upsertReportPayload(payload: JsonObject): Result<Unit> {
        return try {
            supabase.postgrest["test_reports"].upsert(payload)
            Result.success(Unit)
        } catch (e: Exception) {
            val errorMsg = e.message ?: "Unknown Error"
            Log.e("SupabaseSync", "Failed to upsert test_report: $errorMsg", e)
            Result.failure(Exception("Cloud Sync failed: $errorMsg"))
        }
    }

    suspend fun deleteDocument(
        tableName: String,
        column: String,
        value: Any
    ): Result<Unit> {
        return try {
            supabase.postgrest[tableName].delete {
                filter {
                    eq(column, value)
                }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("SupabaseSync", "Failed to delete from $tableName", e)
            Result.failure(e)
        }
    }

    suspend inline fun <reified T : Any> fetchDocument(
        tableName: String,
        column: String,
        value: Any
    ): T? {
        return try {
            supabase.postgrest[tableName]
                .select { filter { eq(column, value) } }
                .decodeSingleOrNull<T>()
        } catch (e: Exception) {
            Log.e("SupabaseSync", "Failed to fetch from $tableName", e)
            null
        }
    }

    suspend fun fetchSummaries(userId: String): List<ReportSummary> {
        return try {
            supabase.postgrest["report_summaries"]
                .select { filter { eq("userId", userId) } }
                .decodeList<ReportSummary>()
        } catch (e: Exception) {
            Log.e("SupabaseSync", "Failed to fetch summaries", e)
            emptyList()
        }
    }

    suspend fun pullInitialData(userId: String) = withContext(Dispatchers.IO) {
        try {
            Log.d("SupabaseSync", "Starting initial data pull for user: $userId")
            
            // 1. Pull Projects
            val projects = supabase.postgrest["projects"]
                .select { filter { eq("userId", userId) } }
                .decodeList<Project>()
            
            projects.forEach { projectDao.insertProject(it.copy(isSynced = true)) }

            // 2. Pull Boreholes
            val boreholes = supabase.postgrest["boreholes"]
                .select { filter { eq("userId", userId) } }
                .decodeList<Borehole>()
            
            boreholes.forEach { projectDao.insertBorehole(it.copy(isSynced = true)) }

            // 3. Pull Report Summaries
            val summaries = supabase.postgrest["report_summaries"]
                .select { filter { eq("userId", userId) } }
                .decodeList<ReportSummary>()
            
            summaries.forEach { cloudSummary ->
                val existing = reportSummaryDao.getReportSummaryById(cloudSummary.reportId, userId)
                if (existing == null) {
                    reportSummaryDao.insertReportSummary(cloudSummary.copy(isSynced = true, hasLocalDetails = false))
                } else {
                    reportSummaryDao.insertReportSummary(cloudSummary.copy(isSynced = true, hasLocalDetails = existing.hasLocalDetails))
                }
            }

            Log.d("SupabaseSync", "Initial data pull completed for user: $userId")
        } catch (e: Exception) {
            Log.e("SupabaseSync", "Failed to pull initial data", e)
        }
    }
}
