package com.example.soillab.repository

import com.example.soillab.project.Borehole
import com.example.soillab.project.Project
import com.example.soillab.project.ProjectDao
import com.example.soillab.sync.FirestoreSyncManager
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import android.util.Log

/**
 * 🏗️ واجهة المستودع (Interface): تحدد العمليات المتاحة للمشاريع والجسات.
 * المسار الصحيح: com.example.soillab.repository
 */
interface ProjectRepository {
    // --- عمليات المشاريع ---
    fun getAllProjects(userId: String): Flow<List<Project>>
    suspend fun getProjectById(id: String, userId: String): Project?
    suspend fun saveProject(project: Project)
    suspend fun deleteProject(projectId: String, userId: String)

    // --- عمليات الجسات (Boreholes) ---
    fun getAllBoreholes(userId: String): Flow<List<Borehole>>
    fun getBoreholesForProject(projectId: String, userId: String): Flow<List<Borehole>>
    suspend fun getBoreholeById(id: String, userId: String): Borehole?
    suspend fun saveBorehole(borehole: Borehole)
    suspend fun deleteBorehole(boreholeId: String, userId: String)
}

/**
 * ⚙️ التنفيذ الفعلي للمستودع (Implementation).
 * يربط بين الواجهة وقاعدة البيانات (ReportDao).
 */
@Singleton
class ProjectRepositoryImpl @Inject constructor(
    private val projectDao: ProjectDao,
    private val syncManager: FirestoreSyncManager
) : ProjectRepository {

    private val repositoryScope = CoroutineScope(Dispatchers.IO)

    override fun getAllProjects(userId: String): Flow<List<Project>> = projectDao.getAllProjects(userId)

    override suspend fun getProjectById(id: String, userId: String): Project? = projectDao.getProjectById(id, userId).firstOrNull()

    override suspend fun saveProject(project: Project) {
        // 1. Save Locally (Primary)
        projectDao.insertProject(project)
        
        // 2. Sync to Cloud (Background)
        repositoryScope.launch {
            try {
                // Use .first() to get the current state for sync
                val updatedProject = projectDao.getProjectById(project.id, project.userId).first()
                if (updatedProject != null) {
                    val path = "users/${project.userId}/projects"
                    syncManager.syncDocument(path, project.id, updatedProject)
                }
            } catch (e: Exception) {
                Log.w("ProjectRepo", "Cloud sync failed for project: ${project.id}", e)
            }
        }
    }

    override suspend fun deleteProject(projectId: String, userId: String) {
        // 1. Delete Locally
        projectDao.deleteProjectById(projectId, userId)
        
        // 2. Delete from Cloud (Background)
        repositoryScope.launch {
            try {
                val path = "users/$userId/projects"
                syncManager.deleteDocument(path, projectId)
            } catch (e: Exception) {
                Log.w("ProjectRepo", "Cloud delete failed for project: $projectId", e)
            }
        }
    }

    override fun getAllBoreholes(userId: String): Flow<List<Borehole>> = projectDao.getAllBoreholes(userId)

    override fun getBoreholesForProject(projectId: String, userId: String): Flow<List<Borehole>> =
        projectDao.getBoreholesForProject(projectId, userId)

    override suspend fun getBoreholeById(id: String, userId: String): Borehole? = projectDao.getBoreholeById(id, userId).firstOrNull()

    override suspend fun saveBorehole(borehole: Borehole) {
        // 1. Save Locally
        projectDao.insertBorehole(borehole)
        
        // 2. Sync to Cloud (Background)
        repositoryScope.launch {
            try {
                // Use .first() to get the current state for sync
                val updatedBorehole = projectDao.getBoreholeById(borehole.boreholeId, borehole.userId).first()
                if (updatedBorehole != null) {
                    val path = "users/${borehole.userId}/boreholes"
                    syncManager.syncDocument(path, borehole.boreholeId, updatedBorehole)
                }
            } catch (e: Exception) {
                Log.w("ProjectRepo", "Cloud sync failed for borehole: ${borehole.boreholeId}", e)
            }
        }
    }

    override suspend fun deleteBorehole(boreholeId: String, userId: String) {
        // 1. Delete Locally
        projectDao.deleteBoreholeById(boreholeId, userId)
        
        // 2. Delete from Cloud (Background)
        repositoryScope.launch {
            try {
                val path = "users/$userId/boreholes"
                syncManager.deleteDocument(path, boreholeId)
            } catch (e: Exception) {
                Log.w("ProjectRepo", "Cloud delete failed for borehole: $boreholeId", e)
            }
        }
    }
}
