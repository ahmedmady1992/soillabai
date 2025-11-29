package com.example.soillab.repository

import com.example.soillab.project.Borehole
import com.example.soillab.project.Project
import com.example.soillab.project.ProjectDao
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull

/**
 * 🏗️ واجهة المستودع (Interface): تحدد العمليات المتاحة للمشاريع والجسات.
 * المسار الصحيح: com.example.soillab.repository
 */
interface ProjectRepository {
    // --- عمليات المشاريع ---
    val projects: Flow<List<Project>>
    suspend fun getProjectById(id: UUID): Project?
    suspend fun saveProject(project: Project)
    suspend fun deleteProject(projectId: String) // Keep as String for external calls to this repository

    // --- عمليات الجسات (Boreholes) ---
    val boreholes: Flow<List<Borehole>>
    fun getBoreholesForProject(projectId: UUID): Flow<List<Borehole>>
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
    private val projectDao: ProjectDao
) : ProjectRepository {

    override val projects: Flow<List<Project>> = projectDao.getAllProjects()

    override suspend fun getProjectById(id: UUID): Project? = projectDao.getProjectById(id).firstOrNull()

    override suspend fun saveProject(project: Project) = projectDao.insertProject(project)

    override suspend fun deleteProject(projectId: String) = projectDao.deleteProjectById(UUID.fromString(projectId))

    override val boreholes: Flow<List<Borehole>> = projectDao.getAllBoreholes()

    override fun getBoreholesForProject(projectId: UUID): Flow<List<Borehole>> =
        projectDao.getBoreholesForProject(projectId)

    override suspend fun getBoreholeById(id: String): Borehole? = projectDao.getBoreholeById(id).firstOrNull()

    override suspend fun saveBorehole(borehole: Borehole) = projectDao.insertBorehole(borehole)

    override suspend fun deleteBorehole(boreholeId: String) = projectDao.deleteBoreholeById(boreholeId)
}
