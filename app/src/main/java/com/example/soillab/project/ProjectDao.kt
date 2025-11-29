package com.example.soillab.project

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
import java.util.UUID

@Dao
interface ProjectDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProject(project: Project)

    @Query("SELECT * FROM projects WHERE id = :projectId") // Changed projectId to id
    suspend fun getProjectById(projectId: UUID): Project? // Changed return type to Project? and made suspend

    @Query("SELECT * FROM projects ORDER BY dateCreated DESC")
    fun getAllProjects(): Flow<List<Project>>

    @Query("DELETE FROM projects WHERE id = :projectId") // Changed projectId to id
    suspend fun deleteProject(projectId: UUID)
}