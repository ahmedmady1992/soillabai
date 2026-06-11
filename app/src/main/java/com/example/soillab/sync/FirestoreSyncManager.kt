package com.example.soillab.sync

import android.util.Log
import com.example.soillab.data.*
import com.example.soillab.project.Borehole
import com.example.soillab.project.Project
import com.example.soillab.project.ProjectDao
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Singleton
class FirestoreSyncManager @Inject constructor(
    private val projectDao: ProjectDao,
    private val reportSummaryDao: ReportSummaryDao
) {
    // Use the explicitly configured "reports" instance as primary
    private val db by lazy { 
        try {
            FirebaseFirestore.getInstance("reports")
        } catch (e: Exception) {
            Log.e("FirestoreSync", "Named instance 'reports' failed, using default", e)
            FirebaseFirestore.getInstance()
        }
    }

    suspend fun <T : Any> syncDocument(
        collectionPath: String,
        documentId: String,
        data: T
    ): Result<Unit> {
        return try {
            db.collection(collectionPath)
                .document(documentId)
                .set(data, SetOptions.merge())
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteDocument(
        collectionPath: String,
        documentId: String
    ): Result<Unit> {
        return try {
            db.collection(collectionPath)
                .document(documentId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Pulls initial user data from Cloud Firestore on login.
     * This ensures the engineer has their projects and summaries available immediately.
     */
    suspend fun pullInitialData(userId: String) = withContext(Dispatchers.IO) {
        try {
            Log.d("FirestoreSync", "Starting initial data pull for user: $userId")
            // 1. Pull Projects
            val projects = db.collection("users/$userId/projects")
                .get().await()
                .toObjects(Project::class.java)
            
            projects.forEach { projectDao.insertProject(it.copy(isSynced = true)) }

            // 2. Pull Boreholes
            val boreholes = db.collection("users/$userId/boreholes")
                .get().await()
                .toObjects(Borehole::class.java)
            
            boreholes.forEach { projectDao.insertBorehole(it.copy(isSynced = true)) }

            // 3. Pull Report Summaries
            val summaries = db.collection("users/$userId/report_summaries")
                .get().await()
                .toObjects(ReportSummary::class.java)
            
            summaries.forEach { reportSummaryDao.insertReportSummary(it.copy(isSynced = true)) }

            Log.d("FirestoreSync", "Initial data pull completed for user: $userId")
        } catch (e: Exception) {
            Log.e("FirestoreSync", "Failed to pull initial data", e)
        }
    }
}
