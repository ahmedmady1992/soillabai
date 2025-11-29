package com.example.soillab.repository

import com.example.soillab.data.Borehole
import com.example.soillab.data.Project
import com.example.soillab.data.ReportDao
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow

/**
 * 🏗️ واجهة المستودع (Interface): تحدد العمليات المتاحة للمشاريع والجسات.
 * المسار الصحيح: com.example.soillab.repository
 */
interface ProjectRepository {
    // --- عمليات المشاريع ---
    val projects: Flow<List<Project>>
    suspend fun getProjectById(id: String): Project?
    suspend fun saveProject(project: Project)
    suspend fun deleteProject(projectId: String)

    // --- عمليات الجسات (Boreholes) ---
    val boreholes: Flow<List<Borehole>>
    fun getBoreholesForProject(projectId: String): Flow<List<Borehole>>
    suspend fun getBoreholeById(id: String): Borehole?
    suspend fun saveBorehole(borehole: Borehole)
    suspend fun deleteBorehole(boreholeId: String)
}

/**
 * ⚙️ التنفيذ الفعلي للمستودع (Implementation).
 * يربط بين الواجهة وقاعدة البيانات (ReportDao).
 */
@Singleton
class ProjectRepositoryImpl @Inject constructor(
    private val reportDao: ReportDao
) : ProjectRepository {

    override val projects: Flow<List<Project>> = reportDao.getAllProjects()

    override suspend fun getProjectById(id: String): Project? = reportDao.getProjectById(id)

    override suspend fun saveProject(project: Project) = reportDao.insertProject(project)

    override suspend fun deleteProject(projectId: String) = reportDao.deleteProjectById(projectId)

    override val boreholes: Flow<List<Borehole>> = reportDao.getAllBoreholes()

    override fun getBoreholesForProject(projectId: String): Flow<List<Borehole>> =
        reportDao.getBoreholesForProject(projectId)

    override suspend fun getBoreholeById(id: String): Borehole? = reportDao.getBoreholeById(id)

    override suspend fun saveBorehole(borehole: Borehole) = reportDao.insertBorehole(borehole)

    override suspend fun deleteBorehole(boreholeId: String) = reportDao.deleteBoreholeById(boreholeId)
}