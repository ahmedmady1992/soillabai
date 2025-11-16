package com.example.soillab.data.repository

import com.example.soillab.data.Borehole
import com.example.soillab.data.Project
import com.example.soillab.data.ReportDao
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/**
 * واجهة خاصة فقط بالمشاريع والجسات (Boreholes).
 */
interface ProjectRepository {
    val projects: Flow<List<Project>>
    suspend fun getProjectById(id: String): Project?
    suspend fun saveProject(project: Project)
    suspend fun deleteProject(projectId: String)

    val boreholes: Flow<List<Borehole>>
    fun getBoreholesForProject(projectId: String): Flow<List<Borehole>>
    suspend fun getBoreholeById(id: String): Borehole?
    suspend fun saveBorehole(borehole: Borehole)
    suspend fun deleteBorehole(boreholeId: String)
}

/**
 * التنفيذ الفعلي باستخدام Hilt Inject.
 */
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