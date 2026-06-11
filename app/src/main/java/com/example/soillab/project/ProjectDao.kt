package com.example.soillab.project

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ProjectDao {

    // ==========================================
    //  المشاريع (Projects)
    // ==========================================

    @Query("SELECT * FROM projects WHERE userId = :userId OR userId = '' OR userId IS NULL OR :userId = '' ORDER BY dateCreated DESC")
    fun getAllProjects(userId: String): Flow<List<Project>>

    @Query("SELECT * FROM projects WHERE id = :id AND (userId = :userId OR userId = '' OR userId IS NULL)")
    fun getProjectById(id: String, userId: String): Flow<Project?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProject(project: Project)

    @Query("DELETE FROM projects WHERE id = :projectId AND userId = :userId")
    suspend fun deleteProjectById(projectId: String, userId: String)

    // ==========================================
    //  الجسات (Boreholes)
    // ==========================================

    @Query("SELECT * FROM boreholes WHERE projectId = :projectId AND (userId = :userId OR userId = '' OR userId IS NULL) ORDER BY dateCreated DESC")
    fun getBoreholesForProject(projectId: String, userId: String): Flow<List<Borehole>>
    
    @Query("SELECT * FROM boreholes WHERE userId = :userId OR userId = '' OR userId IS NULL OR :userId = '' ORDER BY dateCreated DESC")
    fun getAllBoreholes(userId: String): Flow<List<Borehole>>

    @Query("SELECT * FROM boreholes WHERE boreholeId = :id AND (userId = :userId OR userId = '' OR userId IS NULL)")
    fun getBoreholeById(id: String, userId: String): Flow<Borehole?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBorehole(borehole: Borehole)

    @Update
    suspend fun updateBorehole(borehole: Borehole)

    @Query("DELETE FROM boreholes WHERE boreholeId = :boreholeId AND userId = :userId")
    suspend fun deleteBoreholeById(boreholeId: String, userId: String)
}
