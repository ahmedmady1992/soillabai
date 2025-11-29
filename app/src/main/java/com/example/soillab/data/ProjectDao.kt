package com.example.soillab.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.soillab.project.Borehole
import com.example.soillab.project.Project
import kotlinx.coroutines.flow.Flow
import java.util.UUID

@Dao
interface ProjectDao {

    // ==========================================
    //  المشاريع (Projects)
    // ==========================================

    @Query("SELECT * FROM projects ORDER BY dateCreated DESC")
    fun getAllProjects(): Flow<List<Project>>

    @Query("SELECT * FROM projects WHERE id = :id")
    suspend fun getProjectById(id: UUID): Project?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProject(project: Project)

    @Query("DELETE FROM projects WHERE id = :projectId")
    suspend fun deleteProjectById(projectId: UUID)

    // ==========================================
    //  الجسات (Boreholes)
    // ==========================================

    @Query("SELECT * FROM boreholes WHERE projectId = :projectId ORDER BY dateCreated DESC")
    fun getBoreholesForProject(projectId: UUID): Flow<List<Borehole>>
    
    @Query("SELECT * FROM boreholes ORDER BY dateCreated DESC")
    fun getAllBoreholes(): Flow<List<Borehole>>

    @Query("SELECT * FROM boreholes WHERE boreholeId = :id")
    fun getBoreholeFlow(id: String): Flow<Borehole?>

    @Query("SELECT * FROM boreholes WHERE boreholeId = :id")
    suspend fun getBoreholeById(id: String): Borehole?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBorehole(borehole: Borehole)

    @Update
    suspend fun updateBorehole(borehole: Borehole)

    @Query("DELETE FROM boreholes WHERE boreholeId = :boreholeId")
    suspend fun deleteBoreholeById(boreholeId: String)
}
